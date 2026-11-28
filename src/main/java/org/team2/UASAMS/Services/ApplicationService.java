package org.team2.UASAMS.Services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.team2.UASAMS.Entities.Application;
import org.team2.UASAMS.Entities.ApplicationAnswer;
import org.team2.UASAMS.Entities.ApplicationDocument;
import org.team2.UASAMS.Entities.Scholarship;
import org.team2.UASAMS.Entities.ScholarshipQuestion;
import org.team2.UASAMS.Entities.StudentUser;
import org.team2.UASAMS.Entities.User;
import org.team2.UASAMS.Entities.Enums.ApplicationStatus;
import org.team2.UASAMS.Entities.Enums.ScholarshipQuestionInputType;
import org.team2.UASAMS.Entities.Enums.ScholarshipStatus;
import org.team2.UASAMS.Repos.ApplicationDocumentRepository;
import org.team2.UASAMS.Repos.ApplicationRepository;
import org.team2.UASAMS.Repos.ScholarshipRepository;
import org.team2.UASAMS.Repos.StudentUserRepository;

import jakarta.transaction.Transactional;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final StudentUserRepository studentUserRepository;
    private final ApplicationAnswerService applicationAnswerService;
    private final ApplicationDocumentRepository applicationDocumentRepository;

    private static final Path UPLOAD_DIR = Paths.get("uploads", "applications");

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ScholarshipRepository scholarshipRepository,
            StudentUserRepository studentUserRepository,
            ApplicationAnswerService applicationAnswerService,
            ApplicationDocumentRepository applicationDocumentRepository) {
        this.applicationRepository = applicationRepository;
        this.scholarshipRepository = scholarshipRepository;
        this.studentUserRepository = studentUserRepository;
        this.applicationAnswerService = applicationAnswerService;
        this.applicationDocumentRepository = applicationDocumentRepository;
    }

    /**
     * Starts a new DRAFT application for the student and scholarship, or returns
     * the existing application if the student has already started/submitted one.
     */
    @Transactional
    public Application startOrResumeApplication(Long scholarshipId, User currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("You must be signed in as a student to apply.");
        }

        StudentUser studentUser = studentUserRepository.findById(currentUser.getId())
                .orElseThrow(() -> new AccessDeniedException("Only registered student accounts can apply for scholarships."));

        Scholarship scholarship = scholarshipRepository.findById(scholarshipId)
                .orElseThrow(() -> new NoSuchElementException("Scholarship not found"));

        Optional<Application> existing = applicationRepository.findByStudentUser(studentUser).stream()
                .filter(app -> app.getScholarship().getId().equals(scholarshipId))
                .findFirst();

        if (existing.isPresent()) {
            return existing.get();
        }

        return createApplication(studentUser, scholarship);
    }

    @Transactional
    public Application createApplication(StudentUser studentUser, Scholarship scholarship) {
        if (studentUser == null || scholarship == null) {
            throw new IllegalArgumentException("StudentUser and Scholarship must not be null");
        }
        if (scholarship.getEligibleMajors() == null || scholarship.getEligibleMajors().isEmpty()) {
            throw new IllegalStateException("This scholarship has no eligible majors configured.");
        }
        if (studentUser.getMajor() == null || !scholarship.getEligibleMajors().contains(studentUser.getMajor())) {
            throw new IllegalStateException("Student's major is not eligible for this scholarship.");
        }
        if (scholarship.getStatus() != ScholarshipStatus.OPEN) {
            throw new IllegalStateException("Cannot apply to a scholarship that is not OPEN");
        }
        if (scholarship.getDeadline() != null && scholarship.getDeadline().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("The application deadline for this scholarship has passed");
        }

        boolean alreadyApplied = applicationRepository.findByStudentUser(studentUser).stream()
                .anyMatch(existing -> existing.getScholarship().getId().equals(scholarship.getId()));
        if (alreadyApplied) {
            throw new IllegalStateException("Student has already started or submitted an application for this scholarship");
        }

        Application application = new Application();
        application.setStatus(ApplicationStatus.DRAFT);

        // Synchronize bidirectional links on both parent entities
        studentUser.addApplication(application);
        scholarship.addApplication(application);

        return applicationRepository.save(application);
    }

    /**
     * Deletes a specific uploaded document from a DRAFT application and unlinks its answer.
     */
    @Transactional
    public void deleteApplicationDocument(Long applicationId, Long documentId, Long studentId) {
        Application application = getOwnedApplication(applicationId, studentId);

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalStateException("Cannot delete documents from a submitted application.");
        }

        ApplicationDocument doc = applicationDocumentRepository.findById(documentId)
                .orElseThrow(() -> new NoSuchElementException("Document not found"));

        if (doc.getApplication() == null || !doc.getApplication().getId().equals(application.getId())) {
            throw new AccessDeniedException("Document does not belong to this application.");
        }

        deleteStoredFileQuietly(doc.getFilePath());
        application.removeDocument(doc);
        applicationDocumentRepository.delete(doc);
    }

    /**
     * Deletes a DRAFT application owned by the given student, removing any uploaded
     * files from disk and unlinking all bidirectional entity relationships.
     */
    @Transactional
    public void deleteApplication(Long applicationId, Long studentId) {
        Application application = getOwnedApplication(applicationId, studentId);

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT applications can be deleted.");
        }
        
        // 1. Delete uploaded files from disk and unlink documents
        for (ApplicationDocument doc : List.copyOf(application.getDocuments())) {
            deleteStoredFileQuietly(doc.getFilePath());
            application.removeDocument(doc);
        }

        // 2. Unlink answers from both ScholarshipQuestion and Application
        for (ApplicationAnswer answer : List.copyOf(application.getAnswers())) {
            if (answer.getQuestion() != null) {
                answer.getQuestion().removeAnswer(answer);
            }
            application.removeAnswer(answer);
        }

        // 3. Unlink from StudentUser and Scholarship
        if (application.getStudentUser() != null) {
            application.getStudentUser().removeApplication(application);
        }
        if (application.getScholarship() != null) {
            application.getScholarship().removeApplication(application);
        }

        // 4. Delete the application record
        applicationRepository.delete(application);
    }

    /**
     * Saves draft answers (TEXT, NUMBER, ENUM, etc.) and uploaded files (FILE) for an application.
     */
    @Transactional
    public void saveDraftResponses(
            Long applicationId,
            Long studentId,
            Map<String, String> allParams,
            Map<String, MultipartFile> fileParams) {

        Application application = getOwnedApplication(applicationId, studentId);

        if (application.getStatus() == ApplicationStatus.SUBMITTED) {
            throw new IllegalStateException("Cannot modify an application that has already been submitted.");
        }

        List<ScholarshipQuestion> questions = application.getScholarship().getQuestions();

        for (ScholarshipQuestion question : questions) {
            String paramKey = "question_" + question.getId();

            if (question.getInputType() == ScholarshipQuestionInputType.FILE) {
                MultipartFile uploadedFile = (fileParams != null) ? fileParams.get(paramKey) : null;
                if (uploadedFile != null && !uploadedFile.isEmpty()) {
                    storeApplicationFile(application, question, uploadedFile);
                }
            } else {
                String submittedValue = (allParams != null) ? allParams.get(paramKey) : null;
                if (submittedValue != null && !submittedValue.isBlank()) {
                    applicationAnswerService.createApplicationAnswer(submittedValue, application, question);
                }
            }
        }
    }

    @Transactional
    public Application submitApplication(
            Long applicationId,
            Long studentId,
            Map<String, String> allParams,
            Map<String, MultipartFile> fileParams) {

        Application application = getOwnedApplication(applicationId, studentId);

        if (application.getStatus() != ApplicationStatus.DRAFT) {
            throw new IllegalStateException("This application has already been submitted.");
        }

        Scholarship scholarship = application.getScholarship();
        if (scholarship == null || scholarship.getStatus() != ScholarshipStatus.OPEN) {
            throw new IllegalStateException("This scholarship is no longer accepting applications.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (scholarship.getDeadline() != null && now.isAfter(scholarship.getDeadline())) {
            throw new IllegalStateException("The application deadline for this scholarship has passed.");
        }

        // Persist any last-second edits from the form before validating required fields
        saveDraftResponses(applicationId, studentId, allParams, fileParams);

        Map<Long, String> savedAnswers = new HashMap<>();
        for (ApplicationAnswer ans : application.getAnswers()) {
            if (ans.getQuestion() != null && ans.getAnswerValue() != null && !ans.getAnswerValue().isBlank()) {
                savedAnswers.put(ans.getQuestion().getId(), ans.getAnswerValue());
            }
        }

        // Enforce all required ScholarshipQuestions
        for (ScholarshipQuestion q : scholarship.getQuestions()) {
            if (q.isRequired()) {
                if (q.getInputType() == ScholarshipQuestionInputType.FILE) {
                    boolean hasFile = savedAnswers.containsKey(q.getId()) && !application.getDocuments().isEmpty();
                    if (!hasFile) {
                        throw new IllegalStateException("Required file upload missing for: \"" + q.getQuestionText() + "\"");
                    }
                } else {
                    String answerVal = savedAnswers.get(q.getId());
                    if (answerVal == null || answerVal.isBlank()) {
                        throw new IllegalStateException("Please answer required question: \"" + q.getQuestionText() + "\"");
                    }
                }
            }
        }

        application.setStatus(ApplicationStatus.SUBMITTED);
        application.setSubmissionDate(now);

        return applicationRepository.save(application);
    }

    @Transactional
    public ApplicationDetailView getApplicationDetail(Long applicationId, Long studentId) {
        Application app = getOwnedApplication(applicationId, studentId);
        Scholarship scholarship = app.getScholarship();

        List<ScholarshipQuestion> questions = List.copyOf(scholarship.getQuestions());

        Map<Long, String> answersByQuestionId = new HashMap<>();
        for (ApplicationAnswer answer : app.getAnswers()) {
            if (answer.getQuestion() != null) {
                answersByQuestionId.put(answer.getQuestion().getId(), answer.getAnswerValue());
            }
        }

        List<DocumentSummary> documents = app.getDocuments().stream()
                .map(doc -> new DocumentSummary(
                        doc.getId(),
                        doc.getFileName(),
                        doc.getDocumentType(),
                        doc.getUploadTime()))
                .toList();

        return new ApplicationDetailView(
                app.getId(),
                scholarship.getId(),
                scholarship.getName(),
                scholarship.getDescription(),
                scholarship.getAwardAmount(),
                scholarship.getDeadline(),
                app.getStatus(),
                app.getSubmissionDate(),
                questions,
                answersByQuestionId,
                documents
        );
    }

    private Application getOwnedApplication(Long applicationId, Long studentId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NoSuchElementException("Application not found"));

        if (app.getStudentUser() == null || !app.getStudentUser().getId().equals(studentId)) {
            throw new AccessDeniedException("You cannot access another student's application");
        }
        return app;
    }

    private void storeApplicationFile(Application application, ScholarshipQuestion question, MultipartFile file) {
        try {
            Files.createDirectories(UPLOAD_DIR);

            String originalFilename = (file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank())
                    ? Paths.get(file.getOriginalFilename()).getFileName().toString()
                    : "upload.bin";
            String storedFilename = UUID.randomUUID() + "_" + originalFilename;
            Path targetPath = UPLOAD_DIR.resolve(storedFilename);

            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            ApplicationDocument doc = new ApplicationDocument();
            doc.setFileName(originalFilename);
            doc.setStoredFileName(storedFilename);
            doc.setFilePath(targetPath.toString());
            doc.setContentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
            doc.setFileSize(file.getSize());
            doc.setDocumentType("QUESTION_" + question.getId());
            doc.setUploadTime(LocalDateTime.now());

            // Synchronize both sides of Application <-> ApplicationDocument
            application.addDocument(doc);
            applicationDocumentRepository.save(doc);

            // Also record the uploaded filename on ApplicationAnswer so we know which question it satisfies
            applicationAnswerService.createApplicationAnswer(originalFilename, application, question);

        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded file: " + e.getMessage(), e);
        }
    }

    private void deleteStoredFileQuietly(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(Paths.get(filePath));
        } catch (IOException ignored) {
        }
    }

    public record DocumentSummary(
            Long id,
            String fileName,
            String documentType,
            LocalDateTime uploadTime
    ) {}

    public record ApplicationDetailView(
            Long id,
            Long scholarshipId,
            String scholarshipName,
            String scholarshipDescription,
            float awardAmount,
            LocalDateTime deadline,
            ApplicationStatus status,
            LocalDateTime submissionDateTime,
            List<ScholarshipQuestion> questions,
            Map<Long, String> answersByQuestionId,
            List<DocumentSummary> documents
    ) {}
}