package team.projectpulse.student;

/**
 * The outcome of a deactivation request (UC-STU-deactivate-student): the student as she now stands, and whether this
 * request changed her. {@code changed} is false when she was already deactivated (extension 3a), in which case
 * nothing about her account or team assignment was touched.
 */
public record StudentDeactivation(Student student, boolean changed) {
}
