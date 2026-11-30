package team.projectpulse.student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import team.projectpulse.course.Course;
import team.projectpulse.instructor.Instructor;
import team.projectpulse.section.Section;
import team.projectpulse.system.UserUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

/**
 * {@link StudentSecurityService#canChangeStudentLifecycle}, the logic behind the route rule for
 * UC-STU-deactivate-student. Oracle: BR-student-lifecycle (who may) and the use case's extension 1a (who may not).
 */
@ExtendWith(MockitoExtension.class)
class StudentSecurityServiceTest {

    @Mock
    StudentRepository studentRepository;
    @Mock
    UserUtils userUtils;

    @InjectMocks
    StudentSecurityService studentSecurityService;

    Section section;
    Student student;

    @BeforeEach
    void setUp() {
        // Course admin (id 1) owns the course but is not assigned to the course section; instructor (id 2) is
        // assigned to it. The student (id 4) is enrolled in that course section.
        Instructor courseAdmin = instructor(1);
        Course course = new Course("COSC 40993 Senior Design", "Senior design");
        course.setCourseAdmin(courseAdmin);
        this.section = new Section("2023-2024", LocalDate.of(2023, 8, 14), LocalDate.of(2024, 4, 29), true, DayOfWeek.MONDAY, LocalTime.of(23, 59), DayOfWeek.TUESDAY, LocalTime.of(23, 59));
        course.addSection(this.section);
        this.section.addInstructor(instructor(2));
        this.student = new Student("j.smith@abc.edu", "John", "Smith", "j.smith@abc.edu", "123456", true, "student");
        this.student.setId(4);
        this.section.addStudent(this.student);
    }

    @Test
    void testOwningCourseAdminNotAssignedToTheCourseSectionMayDeactivate() {
        given(this.userUtils.getUserId()).willReturn(1);
        given(this.studentRepository.findById(4)).willReturn(Optional.of(this.student));

        assertThat(this.studentSecurityService.canChangeStudentLifecycle(4)).isTrue();
    }

    @Test
    void testInstructorAssignedToTheCourseSectionMayDeactivate() {
        given(this.userUtils.getUserId()).willReturn(2);
        given(this.studentRepository.findById(4)).willReturn(Optional.of(this.student));

        assertThat(this.studentSecurityService.canChangeStudentLifecycle(4)).isTrue();
    }

    @Test
    void testInstructorNeitherOwningNorAssignedMayNot() {
        given(this.userUtils.getUserId()).willReturn(3);
        given(this.studentRepository.findById(4)).willReturn(Optional.of(this.student));

        assertThat(this.studentSecurityService.canChangeStudentLifecycle(4)).isFalse();
    }

    @Test
    void testUnknownStudentIsRefusedRatherThanThrown() {
        given(this.userUtils.getUserId()).willReturn(1);
        given(this.studentRepository.findById(99)).willReturn(Optional.empty());

        assertThat(this.studentSecurityService.canChangeStudentLifecycle(99)).isFalse();
    }

    @Test
    void testCallerNamingHerselfIsRefusedEvenIfOtherwiseAdmitted() {
        // Extension 1a, "an attempt to deactivate her own student account". In the database a student is never a
        // course admin or an assigned instructor, so the clauses above already refuse her, and an integration test
        // cannot tell whether the explicit self-check exists (deleting it left StudentIntegrationTest green). Here
        // the course section also lists an instructor carrying the caller's id, so the self-check is the only thing
        // refusing her and deleting it turns this test red.
        this.section.addInstructor(instructor(4));
        given(this.userUtils.getUserId()).willReturn(4);
        lenient().when(this.studentRepository.findById(4)).thenReturn(Optional.of(this.student)); // unused while the self-check stands

        assertThat(this.studentSecurityService.canChangeStudentLifecycle(4)).isFalse();
    }

    private static Instructor instructor(int id) {
        Instructor instructor = new Instructor("instructor" + id + "@abc.edu", "First", "Last", "instructor" + id + "@abc.edu", "123456", true, "instructor");
        instructor.setId(id);
        return instructor;
    }

}
