package org.team2.UASAMS.Controllers;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.team2.UASAMS.Entities.Scholarship;
import org.team2.UASAMS.Entities.Enums.Major;
import org.team2.UASAMS.Entities.Enums.ScholarshipStatus;
import org.team2.UASAMS.Services.ScholarshipService;

@Controller
@RequestMapping("student/scholarships")
public class ScholarshipSearchController {

    private final ScholarshipService scholarshipService;

    public ScholarshipSearchController(ScholarshipService scholarshipService) {
        this.scholarshipService = scholarshipService;
    }

    /**
     * Displays open scholarships with optional filtering by keyword,
     * major, and award amount range.
     *
     * @param keyword  optional name search string
     * @param major    optional Major enum filter
     * @param minAward optional minimum award amount
     * @param maxAward optional maximum award amount
     * @param model    MVC model
     * @return view name for the scholarship list
     */
    @GetMapping
    public String listOpenScholarships(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String major,
            @RequestParam(required = false) Float minAward,
            @RequestParam(required = false) Float maxAward,
            Model model) {

        List<Scholarship> scholarships = scholarshipService
                .filterOpenScholarships(keyword, major, minAward, maxAward);

        model.addAttribute("scholarships", scholarships);
        model.addAttribute("majors", Major.values());
        model.addAttribute("statuses", ScholarshipStatus.values());

        // Retain filter values so the form re-populates after submit [7]
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedMajor", major);
        model.addAttribute("minAward", minAward);
        model.addAttribute("maxAward", maxAward);

        // Active filter flag for the clear button visibility
        model.addAttribute("filtersActive",
                keyword != null || major != null
                || minAward != null || maxAward != null);

        return "student/scholarship-list";
    }
}