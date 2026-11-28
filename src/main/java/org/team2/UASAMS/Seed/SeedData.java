package org.team2.UASAMS.Seed;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.team2.UASAMS.Entities.*;
import org.team2.UASAMS.Entities.Enums.*;
import org.team2.UASAMS.Repos.*;

@Component
@Profile("seed")
public class SeedData implements CommandLineRunner {

    private final UserRepository userRepo;
    private final ScholarshipRepository scholarshipRepo;
    private final ApplicationRepository applicationRepo;
    private final ApplicationReviewRepository reviewRepo;
    private final AwardSelectionRepository awardRepo;
    private final PasswordEncoder passwordEncoder;

    public SeedData(
            UserRepository userRepo,
            ScholarshipRepository scholarshipRepo,
            ApplicationRepository applicationRepo,
            ApplicationReviewRepository reviewRepo,
            AwardSelectionRepository awardRepo,
            PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.scholarshipRepo = scholarshipRepo;
        this.applicationRepo = applicationRepo;
        this.reviewRepo = reviewRepo;
        this.awardRepo = awardRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepo.count() > 0 || scholarshipRepo.count() > 0) {
            System.out.println(">>> SeedData skipped: database already contains records.");
            return;
        }

        System.out.println(">>> Seeding UASAMS database...");
        String encodedPw = passwordEncoder.encode("password");

        // =========================================================================
        // 1. STAFF, ADMIN, PROVIDER, STEWARD & REVIEWER ACCOUNTS
        // =========================================================================
        User admin = createStaffUser(
                "Jane", "Steward", "admin", "admin@uasams.edu", encodedPw,
                Set.of(UserRole.ROLE_ADMIN, UserRole.ROLE_STEWARD, UserRole.ROLE_REVIEWER)
        );

        User reviewer1 = createStaffUser(
                "Marcus", "Chen", "reviewer1", "mchen@uasams.edu", encodedPw,
                Set.of(UserRole.ROLE_REVIEWER)
        );

        User reviewer2 = createStaffUser(
                "Priya", "Patel", "reviewer2", "ppatel@uasams.edu", encodedPw,
                Set.of(UserRole.ROLE_REVIEWER, UserRole.ROLE_STAFF)
        );

        User provider = createStaffUser(
                "David", "Raytheon", "provider1", "sponsor@aerocorp.com", encodedPw,
                Set.of(UserRole.ROLE_PROVIDER)
        );

        User support = createStaffUser(
                "Elena", "Gomez", "support1", "support@uasams.edu", encodedPw,
                Set.of(UserRole.ROLE_SUPPORT, UserRole.ROLE_STAFF)
        );

        userRepo.saveAll(Set.of(admin, reviewer1, reviewer2, provider, support));

        // =========================================================================
        // 2. STUDENT ACCOUNTS
        // =========================================================================
        StudentUser student1 = createStudent(
                "Alex", "Rivera", "student1", "arivera@uasams.edu", encodedPw,
                23456789, 3.85f, LocalDate.of(2004, 5, 14), LocalDate.of(2027, 5, 15),
                Major.SOFTWARE_ENGINEERING
        );

        StudentUser student2 = createStudent(
                "Maya", "Lin", "student2", "mlin@uasams.edu", encodedPw,
                23456790, 3.94f, LocalDate.of(2005, 1, 22), LocalDate.of(2028, 5, 15),
                Major.COMPUTER_SCIENCE_AND_ENGINEERING
        );

        StudentUser student3 = createStudent(
                "Jordan", "Brooks", "student3", "jbrooks@uasams.edu", encodedPw,
                23456791, 3.42f, LocalDate.of(2003, 11, 3), LocalDate.of(2026, 12, 18),
                Major.AEROSPACE_ENGINEERING
        );

        StudentUser student4 = createStudent(
                "Sophia", "Kowalski", "student4", "skowalski@uasams.edu", encodedPw,
                23456792, 3.71f, LocalDate.of(2004, 8, 29), LocalDate.of(2027, 5, 15),
                Major.BIOMEDICAL_ENGINEERING
        );

        StudentUser student5 = createStudent(
                "Liam", "O'Connor", "student5", "loconnor@uasams.edu", encodedPw,
                23456793, 3.60f, LocalDate.of(2004, 2, 10), LocalDate.of(2027, 12, 15),
                Major.MECHANICAL_ENGINEERING
        );

        userRepo.saveAll(Set.of(student1, student2, student3, student4, student5));

        // =========================================================================
        // 3. SCHOLARSHIPS (Created in DRAFT -> Questions Added -> Transitioned)
        // =========================================================================

        // --- Scholarship 1: OPEN (Computing & Electrical) ---
        Scholarship s1 = new Scholarship();
        s1.setName("UA Engineering Excellence Award");
        s1.setDescription("Merit scholarship recognizing high-achieving computing and electrical engineering undergraduates.");
        s1.setAwardAmount(2500.00f);
        s1.setProviderContact("scholarships@engr.edu");
        s1.setEligibleMajors(Set.of(
                Major.SOFTWARE_ENGINEERING,
                Major.COMPUTER_SCIENCE_AND_ENGINEERING,
                Major.ELECTRICAL_AND_COMPUTER_ENGINEERING
        ));
        s1.setDeadline(LocalDateTime.now().plusMonths(1));
        s1.setDisbursementInstructions("Credited directly to student Bursar account at the start of the semester.");
        s1.setStatus(ScholarshipStatus.DRAFT);

        ScholarshipQuestion s1q1 = createQuestion(
                "Describe a technical software or hardware project you built and what you learned.",
                ScholarshipQuestionInputType.TEXT, true
        );
        ScholarshipQuestion s1q2 = createQuestion(
                "How many hours per week do you commit to engineering clubs, research, or labs?",
                ScholarshipQuestionInputType.NUMBER, true
        );
        ScholarshipQuestion s1q3 = createQuestion(
                "Select your primary class standing (Freshman, Sophomore, Junior, Senior).",
                ScholarshipQuestionInputType.ENUM, false
        );
        s1.addQuestion(s1q1);
        s1.addQuestion(s1q2);
        s1.addQuestion(s1q3);
        s1.setStatus(ScholarshipStatus.OPEN);
        scholarshipRepo.save(s1);

        // --- Scholarship 2: OPEN (All Engineering Majors explicitly selected) ---
        Scholarship s2 = new Scholarship();
        s2.setName("Wildcat First-Generation & Leadership Grant");
        s2.setDescription("Open to all College of Engineering majors demonstrating community leadership and resilience.");
        s2.setAwardAmount(4000.00f);
        s2.setProviderContact("leadership-fund@uasams.edu");
        s2.setEligibleMajors(EnumSet.allOf(Major.class));
        s2.setDeadline(LocalDateTime.now().plusWeeks(3));
        s2.setDisbursementInstructions("Disbursed in two equal installments across Fall and Spring semesters.");
        s2.setStatus(ScholarshipStatus.DRAFT);

        ScholarshipQuestion s2q1 = createQuestion(
                "Share a leadership experience where you overcame a significant challenge.",
                ScholarshipQuestionInputType.TEXT, true
        );
        ScholarshipQuestion s2q2 = createQuestion(
                "How many volunteer or leadership hours did you complete this academic year?",
                ScholarshipQuestionInputType.NUMBER, true
        );
        s2.addQuestion(s2q1);
        s2.addQuestion(s2q2);
        s2.setStatus(ScholarshipStatus.OPEN);
        scholarshipRepo.save(s2);

        // --- Scholarship 3: OPEN (Aerospace, Mechanical & Systems) ---
        Scholarship s3 = new Scholarship();
        s3.setName("Southwest Aerospace & Defense Innovation Fellowship");
        s3.setDescription("Sponsored fellowship for students pursuing careers in propulsion, avionics, or systems design.");
        s3.setAwardAmount(5000.00f);
        s3.setProviderContact("sponsor@aerocorp.com");
        s3.setEligibleMajors(Set.of(
                Major.AEROSPACE_ENGINEERING,
                Major.MECHANICAL_ENGINEERING,
                Major.SYSTEMS_ENGINEERING,
                Major.OPTICAL_SCIENCES_AND_ENGINEERING
        ));
        s3.setDeadline(LocalDateTime.now().plusDays(20));
        s3.setDisbursementInstructions("Direct tuition credit plus $500 conference travel stipend.");
        s3.setStatus(ScholarshipStatus.DRAFT);

        ScholarshipQuestion s3q1 = createQuestion(
                "Explain your career goals in aerospace, defense, or autonomous systems.",
                ScholarshipQuestionInputType.TEXT, true
        );
        s3.addQuestion(s3q1);
        s3.setStatus(ScholarshipStatus.OPEN);
        scholarshipRepo.save(s3);

        // --- Scholarship 4: DRAFT (Admin work-in-progress, hidden from students) ---
        Scholarship s4 = new Scholarship();
        s4.setName("Biomedical & Biosystems Research Stipend (Upcoming)");
        s4.setDescription("Upcoming Spring research award for students conducting wet-lab or medical device research.");
        s4.setAwardAmount(3000.00f);
        s4.setProviderContact("bme-dept@uasams.edu");
        s4.setEligibleMajors(Set.of(
                Major.BIOMEDICAL_ENGINEERING,
                Major.BIOSYSTEMS_ENGINEERING,
                Major.CHEMICAL_ENGINEERING
        ));
        s4.setDeadline(LocalDateTime.now().plusMonths(2));
        s4.setDisbursementInstructions("Paid via research stipend payroll.");
        s4.setStatus(ScholarshipStatus.DRAFT);

        ScholarshipQuestion s4q1 = createQuestion(
                "Provide the name of your faculty research advisor and lab focus.",
                ScholarshipQuestionInputType.TEXT, true
        );
        s4.addQuestion(s4q1);
        scholarshipRepo.save(s4);

        // --- Scholarship 5: CLOSED (With past application, review, and AwardSelection) ---
        Scholarship s5 = new Scholarship();
        s5.setName("Dean's Fall Computing Capstone Award");
        s5.setDescription("Awarded to top senior capstone teams in software and computer engineering.");
        s5.setAwardAmount(1500.00f);
        s5.setProviderContact("dean@engr.edu");
        s5.setEligibleMajors(Set.of(
                Major.SOFTWARE_ENGINEERING,
                Major.COMPUTER_SCIENCE_AND_ENGINEERING
        ));
        s5.setDeadline(LocalDateTime.now().minusDays(10));
        s5.setDisbursementInstructions("One-time Bursar credit.");
        s5.setStatus(ScholarshipStatus.DRAFT);

        ScholarshipQuestion s5q1 = createQuestion(
                "Summarize your senior capstone project architecture and team role.",
                ScholarshipQuestionInputType.TEXT, true
        );
        s5.addQuestion(s5q1);
        s5.setStatus(ScholarshipStatus.OPEN);
        scholarshipRepo.save(s5);

        // =========================================================================
        // 4. APPLICATIONS (Both SUBMITTED and DRAFT states)
        // =========================================================================

        // App 1: Alex Rivera (student1) -> SUBMITTED to s1
        Application app1 = new Application();
        app1.setStatus(ApplicationStatus.SUBMITTED);
        app1.setSubmissionDate(LocalDateTime.now().minusDays(2));
        student1.addApplication(app1);
        s1.addApplication(app1);
        linkAnswer(app1, s1q1, "Built a full-stack Spring Boot scholarship management platform with JPA bidirectional integrity.");
        linkAnswer(app1, s1q2, "12");
        linkAnswer(app1, s1q3, "Junior");
        applicationRepo.save(app1);

        // App 2: Maya Lin (student2) -> SUBMITTED to s1
        Application app2 = new Application();
        app2.setStatus(ApplicationStatus.SUBMITTED);
        app2.setSubmissionDate(LocalDateTime.now().minusDays(1));
        student2.addApplication(app2);
        s1.addApplication(app2);
        linkAnswer(app2, s1q1, "Developed an FPGA-based real-time signal processor for low-power satellite telemetry.");
        linkAnswer(app2, s1q2, "15");
        linkAnswer(app2, s1q3, "Sophomore");
        applicationRepo.save(app2);

        // App 3: Alex Rivera (student1) -> DRAFT on s2
        Application app3 = new Application();
        app3.setStatus(ApplicationStatus.DRAFT);
        student1.addApplication(app3);
        s2.addApplication(app3);
        linkAnswer(app3, s2q1, "Served as lead peer mentor for incoming freshman engineering students...");
        applicationRepo.save(app3);

        // App 4: Jordan Brooks (student3) -> SUBMITTED to s3
        Application app4 = new Application();
        app4.setStatus(ApplicationStatus.SUBMITTED);
        app4.setSubmissionDate(LocalDateTime.now().minusHours(18));
        student3.addApplication(app4);
        s3.addApplication(app4);
        linkAnswer(app4, s3q1, "Designing reusable propulsion test stands and pursuing guidance, navigation, and control systems.");
        applicationRepo.save(app4);

        // App 5: Liam O'Connor (student5) -> DRAFT on s3
        Application app5 = new Application();
        app5.setStatus(ApplicationStatus.DRAFT);
        student5.addApplication(app5);
        s3.addApplication(app5);
        applicationRepo.save(app5);

        // App 6: Maya Lin (student2) -> SUBMITTED to s5 (Closed Capstone Award)
        Application app6 = new Application();
        app6.setStatus(ApplicationStatus.SUBMITTED);
        app6.setSubmissionDate(LocalDateTime.now().minusDays(12));
        student2.addApplication(app6);
        s5.addApplication(app6);
        linkAnswer(app6, s5q1, "Architected a distributed sensor fusion pipeline for autonomous campus shuttles.");
        applicationRepo.save(app6);

        // Transition s5 to CLOSED before adding AwardSelection (required by Scholarship.addAwardSelection)
        s5.setStatus(ScholarshipStatus.CLOSED);
        scholarshipRepo.save(s5);

        // =========================================================================
        // 5. APPLICATION REVIEWS & FINAL AWARD SELECTION
        // =========================================================================
        ApplicationReview rev1 = new ApplicationReview();
        rev1.setRating(9);
        rev1.setComments("Strong technical depth and clean architectural thinking. Great GPA.");
        rev1.setReviewDateTime(LocalDateTime.now().minusDays(1));
        app1.addReview(rev1);
        reviewer1.addConductedReview(rev1);
        reviewRepo.save(rev1);

        ApplicationReview rev2 = new ApplicationReview();
        rev2.setRating(8);
        rev2.setComments("Solid hands-on engineering experience and active lab participation.");
        rev2.setReviewDateTime(LocalDateTime.now().minusHours(12));
        app1.addReview(rev2);
        reviewer2.addConductedReview(rev2);
        reviewRepo.save(rev2);

        ApplicationReview rev3 = new ApplicationReview();
        rev3.setRating(10);
        rev3.setComments("Exceptional FPGA telemetry project and stellar academic record.");
        rev3.setReviewDateTime(LocalDateTime.now().minusHours(6));
        app2.addReview(rev3);
        reviewer1.addConductedReview(rev3);
        reviewRepo.save(rev3);

        ApplicationReview rev4 = new ApplicationReview();
        rev4.setRating(10);
        rev4.setComments("Top capstone architecture in the cohort.");
        rev4.setReviewDateTime(LocalDateTime.now().minusDays(8));
        app6.addReview(rev4);
        reviewer1.addConductedReview(rev4);
        reviewRepo.save(rev4);

        // Award selection on the CLOSED scholarship (s5)
        AwardSelection award1 = new AwardSelection();
        award1.setDecisionDate(LocalDateTime.now().minusDays(5));
        award1.setStatus(AwardSelectionStatus.DISBURSED);
        app6.assignAwardSelection(award1);
        s5.addAwardSelection(award1);
        admin.addDecidedAward(award1);
        awardRepo.save(award1);

        System.out.println(">>> Database seeding complete!");
    }

    // =========================================================================
    // HELPER BUILDERS
    // =========================================================================

    private User createStaffUser(
            String firstName, String lastName, String username, String email,
            String encodedPassword, Set<UserRole> roles) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(encodedPassword);
        user.setEnabled(true);
        user.setRoles(roles);
        return user;
    }

    private StudentUser createStudent(
            String firstName, String lastName, String username, String email,
            String encodedPassword, int studentIdNum, float gpa,
            LocalDate birthday, LocalDate graduationDate, Major major) {
        StudentUser student = new StudentUser();
        student.setFirstName(firstName);
        student.setLastName(lastName);
        student.setUsername(username);
        student.setEmail(email);
        student.setPassword(encodedPassword);
        student.setEnabled(true);
        student.setRoles(Set.of(UserRole.ROLE_STUDENT));
        student.setStudentIdNum(studentIdNum);
        student.setGpa(gpa);
        student.setBirthday(birthday);
        student.setGraduationDate(graduationDate);
        student.setMajor(major);
        return student;
    }

    private ScholarshipQuestion createQuestion(
            String text, ScholarshipQuestionInputType inputType, boolean required) {
        ScholarshipQuestion q = new ScholarshipQuestion();
        q.setQuestionText(text);
        q.setInputType(inputType);
        q.setRequired(required);
        return q;
    }

    private void linkAnswer(Application app, ScholarshipQuestion question, String value) {
        ApplicationAnswer answer = new ApplicationAnswer();
        answer.setAnswerValue(value);
        app.addAnswer(answer);
        question.addAnswer(answer);
    }
}