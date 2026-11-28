package org.team2.UASAMS.Controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.team2.UASAMS.Entities.User;
import org.team2.UASAMS.Services.AuthService;

/**
 * Spring MVC controller handling user authentication pages and initial account
 * registration ({@code /login} and {@code /register}) via {@link AuthService}.
 *
 * @author Team 2
 * @since 11/25/26
 * @see User
 * @see AuthService
 */
@Controller
public class AuthController {

    private final AuthService authService;

    /**
     * Constructs an {@code AuthController} with the required authentication service.
     *
     * @param authService service managing user registration and profile lookups
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Displays the application sign-in page.
     *
     * @return view name for the login template ({@code login})
     */
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /**
     * Displays the new user registration page.
     *
     * @param model UI model populated with an empty {@link User} backing object
     * @return view name for the registration template ({@code register})
     */
    @GetMapping("/register")
    public String signupPage(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    /**
     * Processes a new user registration submission and redirects to the login page on success.
     *
     * @param username  desired unique display username
     * @param email     desired unique email address
     * @param password  raw password to be encoded
     * @param firstName user's first name
     * @param lastName  user's last name
     * @param role      initial role string (defaults to {@code "ROLE_GUEST"})
     * @param model     UI model used to display validation errors on failure
     * @return redirect to {@code /login?registered} on success, or {@code register} on error
     */
    @PostMapping("/register")
    public String registerUser(
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam(defaultValue = "ROLE_GUEST") String role,
            Model model
    ) {
        try {
            authService.signupUser(username, email, password, firstName, lastName, role);
            return "redirect:/login?registered";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
    }
}