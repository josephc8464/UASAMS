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
import org.team2.UASAMS.Entities.User;
import org.team2.UASAMS.Services.ApplicationReviewService;
import org.team2.UASAMS.Services.ApplicationReviewService.ReviewerApplicationDetailView;

@Controller
@RequestMapping("/reviewer")
public class ReviewerController {

    private final ApplicationReviewService reviewService;

    public ReviewerController(ApplicationReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /**
     * Reviewer queue listing all SUBMITTED applications.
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
     * View a single submitted application and submit/edit a review.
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
     * Submit or update the current reviewer's rating and comments on an application.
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
     * Delete an existing review.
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