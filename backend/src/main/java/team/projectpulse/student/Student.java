package team.projectpulse.student;

import team.projectpulse.section.Section;
import team.projectpulse.team.Team;
import team.projectpulse.user.PeerEvaluationUser;
import jakarta.persistence.*;

@Entity
public class Student extends PeerEvaluationUser {

    @ManyToOne(optional = false)
    private Section section;
    @ManyToOne
    private Team team;


    public Student() {
    }

    public Student(String username, String firstName, String lastName, String email, String password, boolean enabled, String roles) {
        super(username, firstName, lastName, email, password, enabled, roles);
    }

    public Section getSection() {
        return section;
    }

    public void setSection(Section section) {
        this.section = section;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }

    /**
     * Whether this student currently owes weekly submissions, per BR-non-submitter-status: her account is active
     * and she is assigned to a team. Only such a student is sent a weekly reminder or listed as missing a peer
     * evaluation. A student deactivated under BR-student-lifecycle, or one not yet (or no longer) on a team, owes
     * nothing, though the evaluations already saved about her are kept and still reported.
     */
    public boolean isActiveOnTeam() {
        return isEnabled() && this.team != null;
    }

}
