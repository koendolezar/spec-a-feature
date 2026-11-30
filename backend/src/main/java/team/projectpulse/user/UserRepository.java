package team.projectpulse.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<PeerEvaluationUser, Integer> {

    Optional<PeerEvaluationUser> findByUsername(String username);

    Optional<PeerEvaluationUser> findByEmail(String email);

    List<PeerEvaluationUser> findByEmailIn(Collection<String> emails);

    /**
     * Only the account's enabled flag, for the check every bearer-token request makes (FR-SEC-active-account).
     * A scalar query, so the user's eagerly fetched associations (a student's course section, course and team) are
     * not loaded on every request. Empty when no account has this id.
     */
    @Query("select u.enabled from PeerEvaluationUser u where u.id = :id")
    Optional<Boolean> findEnabledById(@Param("id") Integer id);

}
