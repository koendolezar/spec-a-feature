package team.projectpulse.security.authorizationmanagers;

import org.jspecify.annotations.Nullable;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;
import team.projectpulse.student.StudentSecurityService;

import java.util.function.Supplier;

/**
 * Guards deactivating a student (UC-STU-deactivate-student), admitting only the course admin who owns the student's
 * course or an instructor assigned to the student's course section, per BR-student-lifecycle, and never the student
 * herself.
 *
 * <p>{@link UserOwnershipAuthorizationManager} is deliberately not reused: it admits the student herself, and it
 * admits only instructors assigned to her course section, not the owning course admin.
 *
 * <p>Reads {@code studentId} and delegates to {@link StudentSecurityService#canChangeStudentLifecycle}.
 */
@Component
public class StudentLifecycleAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final StudentSecurityService studentSecurityService;


    public StudentLifecycleAuthorizationManager(StudentSecurityService studentSecurityService) {
        this.studentSecurityService = studentSecurityService;
    }

    @Override
    public @Nullable AuthorizationResult authorize(Supplier<? extends @Nullable Authentication> authentication, RequestAuthorizationContext context) {
        Integer studentId = PathVariables.readId(context, "studentId");
        if (studentId == null) {
            return new AuthorizationDecision(false);
        }
        return new AuthorizationDecision(
                this.studentSecurityService.canChangeStudentLifecycle(studentId));
    }

}
