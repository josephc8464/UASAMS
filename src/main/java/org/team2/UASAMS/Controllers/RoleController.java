package org.team2.UASAMS.Controllers;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.team2.UASAMS.Entities.StudentUser;
import org.team2.UASAMS.Entities.User;
import org.team2.UASAMS.Entities.Enums.Major;
import org.team2.UASAMS.Services.AuthService;
import org.team2.UASAMS.Services.StudentUserService;

/**
 * Spring MVC controller handling student profile onboarding ({@code /student/signup}),
 * promoting an authenticated base {@link User} into a {@link StudentUser} and refreshing
 * their active Spring Security authorities.
 *
 * @author Team 2
 * @since 11/25/26
 * @see StudentUser
 * @see StudentUserService
 */
@Controller
@RequestMapping("/student/signup")
public class RoleController {

    private final StudentUserService studentUserService;
    private final AuthService authService;

    /**
     * Constructs a {@code RoleController} with required student and authentication services.
     *
     * @param studentUserService service managing {@link StudentUser} promotion and validation
     * @param authService        service retrieving the currently authenticated {@link User}
     */
    public RoleController(StudentUserService studentUserService, AuthService authService) {
        this.studentUserService = studentUserService;
        this.authService = authService;
    }

    /**
     * Displays the student academic profile onboarding form.
     *
     * @param model UI model populated with available {@link Major} options
     * @return view name for the student signup form ({@code student-signup})
     */
    @GetMapping
    public String studentSignUp(Model model) {
        model.addAttribute("majors", Major.values());
        return "student-signup";
    }

    /**
     * Validates student academic details, promotes the logged-in user to a {@link StudentUser},
     * updates the active security context, and redirects to the student home dashboard.
     *
     * @param studentIdNum university student identification number
     * @param major        declared academic {@link Major}
     * @param gpa          cumulative GPA (0.0 to 4.0)
     * @param birthday     student's date of birth
     * @param gradDate     expected graduation date
     * @param model        UI model used to preserve dropdowns and surface errors on failure
     * @return redirect to {@code /student/home} on success, or {@code student-signup} on error
     */
    @PostMapping
    public String studentSignUp(
            @RequestParam int studentIdNum,
            @RequestParam String major,
            @RequestParam float gpa,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthday,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate gradDate,
            Model model) {

        try {
            User currentUser = authService.getLoggedInProfile();

            StudentUser student = studentUserService.createStudentFromExistingUser(
                    currentUser,
                    studentIdNum,
                    gpa,
                    birthday,
                    gradDate,
                    major
            );

            Authentication currentAuth = SecurityContextHolder.getContext().getAuthentication();
            Authentication updatedAuth = new UsernamePasswordAuthenticationToken(
                    student,
                    currentAuth.getCredentials(),
                    student.getAuthorities()
            );
            SecurityContextHolder.getContext().setAuthentication(updatedAuth);

            return "redirect:/student/home";

        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("majors", Major.values());
            model.addAttribute("error", e.getMessage());
            return "student-signup";
        }
    }
}