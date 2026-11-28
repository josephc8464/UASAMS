package org.team2.UASAMS.Services;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.team2.UASAMS.Entities.Application;
import org.team2.UASAMS.Entities.ApplicationAnswer;
import org.team2.UASAMS.Entities.ApplicationReview;
import org.team2.UASAMS.Entities.Scholarship;
import org.team2.UASAMS.Entities.ScholarshipQuestion;
import org.team2.UASAMS.Entities.StudentUser;
import org.team2.UASAMS.Entities.User;
import org.team2.UASAMS.Entities.Enums.ApplicationStatus;
import org.team2.UASAMS.Entities.Enums.UserRole;
import org.team2.UASAMS.Repos.ApplicationRepository;
import org.team2.UASAMS.Repos.ApplicationReviewRepository;
import org.team2.UASAMS.Repos.UserRepository;

import jakarta.transaction.Transactional;

@Service
public class ApplicationReviewService {

    private final ApplicationReviewRepository reviewRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;

    public ApplicationReviewService(
            ApplicationReviewRepository reviewRepository,
            ApplicationRepository applicationRepository,
            UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
    }

    /**
     * Returns all SUBMITTED applications available for committee review.
     */
    @Transactional
    public List<Application> getSubmittedApplicationsForReview() {
        return applicationRepository.findAll().stream()
                .filter(app -> app.getStatus() == ApplicationStatus.SUBMITTED)
                .toList();
    }

    /**
     * Loads full application details, student profile, answers, documents, and reviews
     * for the reviewer inspection page (/reviewer/applications/{id}).
     */
    @Transactional
    public ReviewerApplicationDetailView getApplicationForReview(Long applicationId, User currentUser) {
        User reviewer = requireReviewer(currentUser);

        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NoSuchElementException("Application not found"));

        if (app.getStatus() != ApplicationStatus.SUBMITTED) {
            throw new IllegalStateException("Only SUBMITTED applications can be reviewed.");
        }

        Scholarship scholarship = app.getScholarship();
        StudentUser student = app.getStudentUser();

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

        List<ReviewSummary> allReviews = reviewRepository.findByApplication(app).stream()
                .map(r -> new ReviewSummary(
                        r.getId(),
                        r.getReviewer() != null
                                ? r.getReviewer().getFirstName() + " " + r.getReviewer().getLastName()
                                : "Unknown Reviewer",
                        r.getReviewer() != null && r.getReviewer().getId().equals(reviewer.getId()),
                        r.getRating(),
                        r.getComments(),
                        r.getReviewDateTime()))
                .toList();

        Optional<ApplicationReview> myReviewOpt = reviewRepository.findByApplicationAndReviewer(app, reviewer);
        Integer myRating = myReviewOpt.map(ApplicationReview::getRating).orElse(null);
        String myComments = myReviewOpt.map(ApplicationReview::getComments).orElse("");

        double averageRating = allReviews.stream()
                .mapToInt(ReviewSummary::rating)
                .average()
                .orElse(0.0);

        return new ReviewerApplicationDetailView(
                app.getId(),
                scholarship.getId(),
                scholarship.getName(),
                scholarship.getDescription(),
                scholarship.getAwardAmount(),
                scholarship.getDeadline(),
                app.getSubmissionDate(),
                student != null ? student.getFirstName() + " " + student.getLastName() : "N/A",
                student != null ? student.getStudentIdNum() : 0,
                student != null && student.getMajor() != null ? student.getMajor().name().replace('_', ' ') : "N/A",
                student != null ? student.getGpa() : 0.0f,
                questions,
                answersByQuestionId,
                documents,
                allReviews,
                averageRating,
                myRating,
                myComments
        );
    }

    /**
     * Creates or updates a review for a SUBMITTED application, maintaining bidirectional
     * links on both Application and User (reviewer).
     */
    @Transactional
    public ApplicationReview submitOrUpdateReview(
            Long applicationId,
            User currentUser,
            int rating,
            String comments) {

        User reviewer = requireReviewer(currentUser);

        if (rating < 1 || rating > 10) {
            throw new IllegalArgumentException("Rating must be between 1 and 10.");
        }

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NoSuchElementException("Application not found"));

        if (application.getStatus() != ApplicationStatus.SUBMITTED) {
            throw new IllegalStateException("Only SUBMITTED applications can be reviewed.");
        }

        ApplicationReview review = reviewRepository.findByApplicationAndReviewer(application, reviewer)
                .orElseGet(() -> {
                    ApplicationReview newReview = new ApplicationReview();
                    application.addReview(newReview);
                    reviewer.addConductedReview(newReview);
                    return newReview;
                });

        review.setRating(rating);
        review.setComments(comments != null ? comments.trim() : "");
        review.setReviewDateTime(LocalDateTime.now());

        return reviewRepository.save(review);
    }

    /**
     * Deletes a review and unlinks it cleanly from both Application and User (reviewer).
     */
    @Transactional
    public void deleteReview(Long reviewId, User currentUser) {
        User reviewer = requireReviewer(currentUser);

        ApplicationReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NoSuchElementException("Review not found"));

        boolean isOwner = review.getReviewer() != null && review.getReviewer().getId().equals(reviewer.getId());
        boolean isAdmin = reviewer.getRoles().contains(UserRole.ROLE_ADMIN);

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You cannot delete another reviewer's evaluation.");
        }

        if (review.getApplication() != null) {
            review.getApplication().removeReview(review);
        }
        if (review.getReviewer() != null) {
            review.getReviewer().removeConductedReview(review);
        }

        reviewRepository.delete(review);
    }

    private User requireReviewer(User currentUser) {
        if (currentUser == null) {
            throw new AccessDeniedException("You must be signed in to review applications.");
        }
        User managedUser = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new AccessDeniedException("User account not found."));

        boolean allowed = managedUser.getRoles().contains(UserRole.ROLE_REVIEWER)
                || managedUser.getRoles().contains(UserRole.ROLE_ADMIN);
        if (!allowed) {
            throw new AccessDeniedException("You do not have permission to review applications.");
        }
        return managedUser;
    }

    public record DocumentSummary(
            Long id,
            String fileName,
            String documentType,
            LocalDateTime uploadTime
    ) {}

    public record ReviewSummary(
            Long id,
            String reviewerName,
            boolean ownedByCurrentReviewer,
            int rating,
            String comments,
            LocalDateTime reviewDateTime
    ) {}

    public record ReviewerApplicationDetailView(
            Long applicationId,
            Long scholarshipId,
            String scholarshipName,
            String scholarshipDescription,
            float awardAmount,
            LocalDateTime deadline,
            LocalDateTime submissionDate,
            String applicantName,
            int studentIdNum,
            String applicantMajor,
            float applicantGpa,
            List<ScholarshipQuestion> questions,
            Map<Long, String> answersByQuestionId,
            List<DocumentSummary> documents,
            List<ReviewSummary> reviews,
            double averageRating,
            Integer myRating,
            String myComments
    ) {}
}