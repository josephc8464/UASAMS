package org.team2.UASAMS.Services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.team2.UASAMS.Entities.Scholarship;
import org.team2.UASAMS.Entities.ScholarshipQuestion;
import org.team2.UASAMS.Entities.Enums.ScholarshipQuestionInputType;
import org.team2.UASAMS.Entities.Enums.ScholarshipStatus;
import org.team2.UASAMS.Repos.ScholarshipQuestionRepository;
import org.team2.UASAMS.Repos.ScholarshipRepository;

/**
 * Service layer for managing custom {@link ScholarshipQuestion} prompts attached to
 * draft {@link Scholarship} listings within the UASAMS system.
 *
 * @author Team 2
 * @since 11/25/26
 * @see ScholarshipQuestion
 * @see ScholarshipQuestionRepository
 */
@Service
public class ScholarshipQuestionService {

    private final ScholarshipQuestionRepository questionRepo;
    private final ScholarshipRepository scholarshipRepo;

    /**
     * Constructs a {@code ScholarshipQuestionService} with required question and scholarship repositories.
     *
     * @param questionRepo    repository for persisting {@link ScholarshipQuestion} records
     * @param scholarshipRepo repository for looking up parent {@link Scholarship} entities
     */
    public ScholarshipQuestionService(
            ScholarshipQuestionRepository questionRepo,
            ScholarshipRepository scholarshipRepo) {
        this.questionRepo = questionRepo;
        this.scholarshipRepo = scholarshipRepo;
    }

    /**
     * Retrieves all custom application questions configured for a given scholarship.
     *
     * @param scholarshipId unique identifier of the parent {@link Scholarship}
     * @return list of {@link ScholarshipQuestion} entities belonging to that scholarship
     */
    public List<ScholarshipQuestion> getQuestionsForScholarship(Long scholarshipId) {
        return questionRepo.findByScholarship_Id(scholarshipId);
    }

    /**
     * Alias for {@link #getQuestionsForScholarship(Long)} retained for backwards compatibility.
     *
     * @param scholarshipId unique identifier of the parent {@link Scholarship}
     * @return list of {@link ScholarshipQuestion} entities belonging to that scholarship
     */
    public List<ScholarshipQuestion> getQuestions(Long scholarshipId) {
        return getQuestionsForScholarship(scholarshipId);
    }

    /**
     * Creates and attaches a new {@link ScholarshipQuestion} to a scholarship in
     * {@link ScholarshipStatus#DRAFT} status.
     *
     * @param scholarshipId unique identifier of the target {@link Scholarship}
     * @param questionText  the prompt text displayed to applicants (required, non-blank)
     * @param inputType     expected response format (defaults to {@link ScholarshipQuestionInputType#TEXT} if null)
     * @param required      {@code true} if applicants must answer this question before submitting
     * @return the persisted {@link ScholarshipQuestion} entity
     * @throws IllegalArgumentException if the scholarship does not exist or {@code questionText} is blank
     * @throws IllegalStateException    if the scholarship is not in {@link ScholarshipStatus#DRAFT} status
     */
    @Transactional
    public ScholarshipQuestion addQuestion(
            Long scholarshipId,
            String questionText,
            ScholarshipQuestionInputType inputType,
            boolean required) {
        Scholarship scholarship = scholarshipRepo.findById(scholarshipId)
                .orElseThrow(() -> new IllegalArgumentException("Scholarship not found"));

        if (questionText == null || questionText.isBlank()) {
            throw new IllegalArgumentException("Question cannot be empty");
        }

        ScholarshipQuestion question = new ScholarshipQuestion();
        question.setQuestionText(questionText.trim());
        question.setRequired(required);
        question.setInputType(inputType != null ? inputType : ScholarshipQuestionInputType.TEXT);

        scholarship.addQuestion(question);

        return questionRepo.save(question);
    }

    /**
     * String-based overload of {@link #addQuestion(Long, String, ScholarshipQuestionInputType, boolean)}
     * that parses {@code inputType} via {@link ScholarshipQuestionInputType#fromString(String)}.
     *
     * @param scholarshipId unique identifier of the target {@link Scholarship}
     * @param questionText  the prompt text displayed to applicants
     * @param required      {@code true} if applicants must answer this question before submitting
     * @param inputType     raw string name or display label of the input type
     */
    @Transactional
    public void addQuestion(
            Long scholarshipId,
            String questionText,
            boolean required,
            String inputType) {
        addQuestion(
                scholarshipId,
                questionText,
                ScholarshipQuestionInputType.fromString(inputType),
                required);
    }

    /**
     * Removes an existing {@link ScholarshipQuestion} from a scholarship currently in
     * {@link ScholarshipStatus#DRAFT} status and synchronizes both sides of the relationship.
     *
     * @param scholarshipId unique identifier of the parent {@link Scholarship}
     * @param questionId    unique identifier of the {@link ScholarshipQuestion} to delete
     * @throws IllegalArgumentException if the scholarship or question does not exist, or the question
     *                                  belongs to a different scholarship
     * @throws IllegalStateException    if the scholarship is not in {@link ScholarshipStatus#DRAFT} status
     */
    @Transactional
    public void deleteQuestion(Long scholarshipId, Long questionId) {
        Scholarship scholarship = scholarshipRepo.findById(scholarshipId)
                .orElseThrow(() -> new IllegalArgumentException("Scholarship not found"));

        ScholarshipQuestion question = questionRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found"));

        if (scholarship.getStatus() != ScholarshipStatus.DRAFT) {
            throw new IllegalStateException("Question cannot be deleted from Scholarship in status " + scholarship.getStatus());
        }

        if (question.getScholarship() == null || !question.getScholarship().getId().equals(scholarshipId)) {
            throw new IllegalArgumentException("Question does not belong to the specified scholarship");
        }

        scholarship.removeQuestion(question);
        questionRepo.delete(question);
    }
}