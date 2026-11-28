package org.team2.UASAMS.Controllers;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.team2.UASAMS.Entities.StudentUser;
import org.team2.UASAMS.Entities.User;

/**
 * Spring MVC controller routing authenticated users to their role-specific landing
 * dashboards ({@code /guest/home}, {@code /faculty/home}, and {@code /student/home}).
 *
 * @author Team 2
 * @since 11/25/26
 * @see User
 * @see StudentUser
 */
@Controller
public class HomeController {

    /**
     * Displays the guest portal home page.
     *
     * @return view name for the guest home page ({@code home-pages/guest-home})
     */
    @GetMapping("/guest/home")
    public String home() {
        return "home-pages/guest-home";
    }

    /**
     * Displays the faculty, reviewer, and administrator portal home page.
     *
     * @param currentUser the authenticated staff or faculty {@link User}
     * @param model       UI model populated with the current user's profile
     * @return view name for the faculty home page ({@code home-pages/faculty-home})
     */
    @GetMapping("/faculty/home")
    public String facultyHome(@AuthenticationPrincipal User currentUser, Model model) {
        model.addAttribute("user", currentUser);
        return "home-pages/faculty-home";
    }

    /**
     * Displays the student portal home page with student-specific academic details when available.
     *
     * @param currentUser the authenticated {@link User} (cast to {@link StudentUser} if applicable)
     * @param model       UI model populated with user and student profile attributes
     * @return view name for the student home page ({@code home-pages/student-home})
     */
    @GetMapping("/student/home")
    public String studentHome(@AuthenticationPrincipal User currentUser, Model model) {
        model.addAttribute("user", currentUser);
        if (currentUser instanceof StudentUser studentUser) {
            model.addAttribute("student", studentUser);
        }
        return "home-pages/student-home";
    }
}