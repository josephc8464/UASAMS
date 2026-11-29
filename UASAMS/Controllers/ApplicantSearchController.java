package org.team2.UASAMS.Controllers;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.team2.UASAMS.Entities.StudentUser;
import org.team2.UASAMS.Entities.Enums.Major;
import org.team2.UASAMS.Services.StudentUserService;

/**
 * Spring MVC controller exposing faculty endpoints for searching
 * and filtering registered StudentUser accounts.
 *
 * @author Team 2
 */
@Controller
@RequestMapping("/faculty/applicants")
public class ApplicantSearchController {

    private final StudentUserService studentUserService;

    public ApplicantSearchController(StudentUserService studentUserService) {
        this.studentUserService = studentUserService;
    }

    /**
     * Displays the applicant search page with optional filtering.
     *
     * @param studentIdNum optional exact student ID number
     * @param firstName    optional partial first name search
     * @param lastName     optional partial last name search
     * @param major        optional Major enum filter
     * @param minGpa       optional minimum GPA filter
     * @param birthdayFrom optional birthday range start
     * @param birthdayTo   optional birthday range end
     * @param model        MVC model
     * @return view name for the applicant search page
     */
    @GetMapping
    public String searchApplicants(
            @RequestParam(required = false) Integer studentIdNum,
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam(required = false) Major major,
            @RequestParam(required = false) Float minGpa,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthdayFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthdayTo,
            Model model) {

        List<StudentUser> students = studentUserService.searchStudents(
                studentIdNum, firstName, lastName, major, minGpa,
                birthdayFrom, birthdayTo);

        model.addAttribute("students", students);
        model.addAttribute("majors", Major.values());

        // Retain filter values for form re-population
        model.addAttribute("studentIdNum", studentIdNum);
        model.addAttribute("firstName", firstName);
        model.addAttribute("lastName", lastName);
        model.addAttribute("selectedMajor", major);
        model.addAttribute("minGpa", minGpa);
        model.addAttribute("birthdayFrom", birthdayFrom);
        model.addAttribute("birthdayTo", birthdayTo);

        // Active filter flag
        model.addAttribute("filtersActive",

            studentIdNum != null ||
            (firstName != null && !firstName.isBlank()) ||
            (lastName != null && !lastName.isBlank()) ||
            major != null ||
            minGpa != null ||
            birthdayFrom != null ||
            birthdayTo != null
        );

        return "faculty/applicant-search";
    }
}