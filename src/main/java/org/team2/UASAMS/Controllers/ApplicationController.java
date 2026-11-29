package org.team2.UASAMS.Controllers;

import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.team2.UASAMS.Entities.Application;
import org.team2.UASAMS.Entities.User;
import org.team2.UASAMS.Services.ApplicationService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Spring MVC controller exposing student endpoints under {@code /applications} for starting,
 * viewing, saving drafts, deleting drafts, and submitting scholarship {@link Application} records
 * via {@link ApplicationService}.
 *
 * @author Team 2
 * @since 11/25/26
 * @see Application
 * @see ApplicationService
 */
@Controller
@RequestMapping("student/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    /**
     * Constructs an {@code ApplicationController} with the required application service.
     *
     * @param applicationService service managing application lifecycle operations
     */
    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /**
     * Starts a new draft application for a scholarship (or resumes an existing one)
     * and redirects to the application form page.
     *
     * @param scholarshipId      unique identifier of the target scholarship
     * @param currentUser        the authenticated student user
     * @param redirectAttributes flash attributes used to surface eligibility or state errors
     * @return redirect to {@code /applications/{id}} on success, or {@code /scholarships} on failure
     */
    @PostMapping("/start/{scholarshipId}")
    public String startApplication(
            @PathVariable Long scholarshipId,
            @AuthenticationPrincipal User currentUser,
            RedirectAttributes redirectAttributes) {
        try {
            Application application = applicationService.startOrResumeApplication(scholarshipId, currentUser);
            return "redirect:/student/applications/" + application.getId();
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/student/scholarships";
        }
    }

    /**
     * Displays the application form with dynamically rendered scholarship questions
     * and any previously saved draft answers or uploaded documents.
     *
     * @param id          unique identifier of the application
     * @param currentUser the authenticated student user
     * @param model       UI model populated with application details
     * @return view name for the student application form ({@code student/detail})
     */
    @GetMapping("/{id}")
    public String viewApplication(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser,
            Model model) {

        var application = applicationService.getApplicationDetail(id, currentUser.getId());

        model.addAttribute("app", application);
        model.addAttribute("applicationId", application.id());
        model.addAttribute("scholarshipName", application.scholarshipName());
        model.addAttribute("status", application.status().name());
        model.addAttribute("submittedAt", application.submissionDateTime());

        return "student/detail";
    }

    /**
     * Saves partial draft answers and uploaded documents without finalizing submission.
     *
     * @param id                 unique identifier of the draft application
     * @param currentUser        the authenticated student user
     * @param allParams          map of submitted form field names to string values
     * @param request            HTTP request used to extract uploaded multipart files
     * @param redirectAttributes flash attributes for post-redirect feedback
     * @return redirect back to {@code /applications/{id}}
     */
    @PostMapping("/{id}/save")
    public String saveDraft(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser,
            @RequestParam Map<String, String> allParams,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            Map<String, MultipartFile> fileParams = extractFiles(request);
            applicationService.saveDraftResponses(id, currentUser.getId(), allParams, fileParams);
            redirectAttributes.addFlashAttribute("successMessage", "Draft saved successfully.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/student/applications/" + id;
    }

    /**
     * Saves all responses, validates required questions and attachments, and submits the application.
     *
     * @param id                 unique identifier of the draft application
     * @param currentUser        the authenticated student user
     * @param allParams          map of submitted form field names to string values
     * @param request            HTTP request used to extract uploaded multipart files
     * @param redirectAttributes flash attributes for post-redirect feedback
     * @return redirect back to {@code /applications/{id}}
     */
    @PostMapping("/{id}/submit")
    public String submitApplication(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser,
            @RequestParam Map<String, String> allParams,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            Map<String, MultipartFile> fileParams = extractFiles(request);
            applicationService.submitApplication(id, currentUser.getId(), allParams, fileParams);
            redirectAttributes.addFlashAttribute("successMessage", "Application submitted successfully!");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/student/applications/" + id;
    }

    /**
     * Deletes an unsubmitted draft application owned by the current student and redirects
     * back to the scholarships listing.
     *
     * @param id                 unique identifier of the draft application to delete
     * @param currentUser        the authenticated student user
     * @param redirectAttributes flash attributes for deletion feedback
     * @return redirect to {@code /scholarships}
     */
    @PostMapping("/{id}/delete")
    public String deleteDraftApplication(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser,
            RedirectAttributes redirectAttributes) {
        try {
            applicationService.deleteApplication(id, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Draft application deleted.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/student/scholarships";
    }

    private Map<String, MultipartFile> extractFiles(HttpServletRequest request) {
        if (request instanceof MultipartHttpServletRequest multipartRequest) {
            return multipartRequest.getFileMap();
        }
        return Map.of();
    }
}