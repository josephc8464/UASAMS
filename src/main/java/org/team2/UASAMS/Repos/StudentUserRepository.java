package org.team2.UASAMS.Repos;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.team2.UASAMS.Entities.StudentUser;
import org.team2.UASAMS.Entities.Enums.Major;

/**
 * Data access repository for managing {@link StudentUser} accounts.
 * <p>
 * Provides lookup and filtering queries for student profiles by email, student ID number,
 * declared {@link Major}, minimum GPA, and graduation date.
 * </p>
 *
 * @author Team 2
 * @since 11/25/26
 * @see StudentUser
 */
public interface StudentUserRepository extends JpaRepository<StudentUser, Long> {
    Optional<StudentUser> findByEmail(String email);
    List<StudentUser> findByStudentIdNum(int studentIdNum);
    List<StudentUser> findByBirthdayGreaterThanEqual(LocalDate birthday);
    List<StudentUser> findByMajor(Major major);
    List<StudentUser> findByGpaGreaterThanEqual(float gpa);
    List<StudentUser> findByFirstName(String firstName);
    List<StudentUser> findByLastName(String lastName);
    List<StudentUser> findByGraduationDateGreaterThan(LocalDate graduationDate);

    @Query("SELECT s FROM StudentUser s WHERE " +
       "(:studentIdNum IS NULL OR s.studentIdNum = :studentIdNum) AND " +
       "(:firstName IS NULL OR LOWER(s.firstName) LIKE LOWER(CONCAT('%', :firstName, '%'))) AND " +
       "(:lastName IS NULL OR LOWER(s.lastName) LIKE LOWER(CONCAT('%', :lastName, '%'))) AND " +
       "(:major IS NULL OR s.major = :major) AND " +
       "(:minGpa IS NULL OR s.gpa >= :minGpa) AND " +
       "(:birthdayFrom IS NULL OR s.birthday >= :birthdayFrom) AND " +
       "(:birthdayTo IS NULL OR s.birthday <= :birthdayTo)")
    List<StudentUser> searchStudents(
            @Param("studentIdNum") Integer studentIdNum,
            @Param("firstName") String firstName,
            @Param("lastName") String lastName,
            @Param("major") Major major,
            @Param("minGpa") Float minGpa,
            @Param("birthdayFrom") LocalDate birthdayFrom,
            @Param("birthdayTo") LocalDate birthdayTo
    );
}