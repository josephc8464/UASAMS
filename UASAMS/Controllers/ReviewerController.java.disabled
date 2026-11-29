package org.team2.UASAMS.Controllers;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.team2.UASAMS.Entities.Application;
import org.team2.UASAMS.Entities.ApplicationReview;
import org.team2.UASAMS.Entities.User;
import org.team2.UASAMS.Services.ApplicationReviewService;
import org.team2.UASAMS.Services.ApplicationReviewService.ReviewerApplicationDetailView;

/**
 * Spring MVC controller exposing committee reviewer endpoints under {@code /reviewer} for
 * viewing submitted applications and submitting, updating, or deleting {@link ApplicationReview}
 * evaluations via {@link ApplicationReviewService}.
 *
 * @author Team 2
 * @since 11/25/26
 * @see ApplicationReview
 * @see ApplicationReviewService
 */
@Controller
@RequestMapping("/reviewer")
public class ReviewerController {

    private final ApplicationReviewService reviewService;

    /**
     * Constructs a {@code ReviewerController} with the required application review service.
     *
     * @param reviewService service managing committee application evaluations
     */
    public ReviewerController(ApplicationReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /**
     * Displays the reviewer dashboard listing all submitted applications awaiting evaluation.
     *
     * @param currentUser the authenticated reviewer or administrator
     * @param model       UI model populated with submitted applications and reviewer profile
     * @return view name for the reviewer dashboard ({@code reviewer/dashboard})
     */
    @GetMapping
    public String reviewerDashboard(
            @AuthenticationPrincipal User currentUser,
            Model model) {

        List<Application> submittedApps = reviewService.getSubmittedApplicationsForReview();
        model.addAttribute("applications", submittedApps);
        model.addAttribute("currentUser", currentUser);
        return "reviewer/dashboard";
    }

    /**
     * Displays a single submitted application alongside applicant details, responses,
     * attachments, and the review submission/edit form.
     *
     * @param id                 unique identifier of the target application
     * @param currentUser        the authenticated reviewer or administrator
     * @param model              UI model populated with {@link ReviewerApplicationDetailView}
     * @param redirectAttributes flash attributes used if access is denied or application is invalid
     * @return view name {@code reviewer/application-detail}, or redirect to {@code /reviewer} on error
     */
    @GetMapping("/applications/{id}")
    public String viewApplicationForReview(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            ReviewerApplicationDetailView detail = reviewService.getApplicationForReview(id, currentUser);
            model.addAttribute("app", detail);
            return "reviewer/application-detail";
        } catch (AccessDeniedException | IllegalStateException | NoSuchElementException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/reviewer";
        }
    }

    /**
     * Submits a new review or updates the current reviewer's existing score and comments
     * on a submitted application.
     *
     * @param id                 unique identifier of the target application
     * @param rating             numeric evaluation score (1–10)
     * @param comments           optional written feedback
     * @param currentUser        the authenticated reviewer
     * @param redirectAttributes flash attributes for confirmation or validation messages
     * @return redirect back to {@code /reviewer/applications/{id}}
     */
    @PostMapping("/applications/{id}/review")
    public String submitReview(
            @PathVariable Long id,
            @RequestParam("rating") int rating,
            @RequestParam(value = "comments", required = false) String comments,
            @AuthenticationPrincipal User currentUser,
            RedirectAttributes redirectAttributes) {
        try {
            reviewService.submitOrUpdateReview(id, currentUser, rating, comments);
            redirectAttributes.addFlashAttribute("successMessage", "Your review has been saved.");
        } catch (IllegalArgumentException | IllegalStateException | AccessDeniedException | NoSuchElementException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reviewer/applications/" + id;
    }

    /**
     * Deletes an existing review evaluation and redirects back to the application inspection page.
     *
     * @param applicationId      unique identifier of the parent application
     * @param reviewId           unique identifier of the review to delete
     * @param currentUser        the authenticated reviewer or administrator
     * @param redirectAttributes flash attributes for deletion feedback
     * @return redirect back to {@code /reviewer/applications/{applicationId}}
     */
    @PostMapping("/applications/{applicationId}/reviews/{reviewId}/delete")
    public String deleteReview(
            @PathVariable Long applicationId,
            @PathVariable Long reviewId,
            @AuthenticationPrincipal User currentUser,
            RedirectAttributes redirectAttributes) {
        try {
            reviewService.deleteReview(reviewId, currentUser);
            redirectAttributes.addFlashAttribute("successMessage", "Review deleted.");
        } catch (AccessDeniedException | NoSuchElementException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/reviewer/applications/" + applicationId;
    }
}