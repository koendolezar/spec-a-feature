package team.projectpulse.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.stereotype.Component;
import team.projectpulse.user.PeerEvaluationUser;
import team.projectpulse.user.UserRepository;

/**
 * Authenticates a validated bearer token only while the account it names is still active (FR-SEC-active-account).
 *
 * <p><strong>Why a token is not enough.</strong> A JWT is signed once, at login, and stays valid for its whole
 * lifetime. Login already refuses a deactivated account ({@code MyUserPrincipal.isEnabled}), but a student who was
 * logged in when she was deactivated would otherwise keep using the token she already holds until it expires.
 * FR-SEC-active-account denies a deactivated account "regardless of otherwise-valid credentials", and a still-valid
 * token is exactly such a credential. So every bearer-token authentication reloads the account the signed
 * {@code userId} claim names and refuses one that is disabled or no longer exists.
 *
 * <p><strong>Where it runs.</strong> The resource server calls this converter after the signature and expiry have
 * been checked and before any route rule is evaluated, so a refused request never reaches an
 * {@code AuthorizationManager} or a controller. The {@link DisabledException} it throws is an
 * {@code AuthenticationException}: the bearer-token filter hands it to the configured entry point, which routes it
 * through {@code ExceptionHandlerAdvice} as a 401. The trade-off is one primary-key lookup per authenticated request,
 * taken instead of keeping token-revocation state.
 *
 * <p>Authorities are still read from the token by the shared {@link JwtAuthenticationConverter}; this class only
 * decides whether the token may be used at all.
 */
@Component
public class ActiveAccountJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final JwtAuthenticationConverter jwtAuthenticationConverter;
    private final UserRepository userRepository;


    public ActiveAccountJwtAuthenticationConverter(JwtAuthenticationConverter jwtAuthenticationConverter, UserRepository userRepository) {
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
        this.userRepository = userRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Integer userId = readUserId(jwt);
        boolean active = userId != null && this.userRepository.findById(userId)
                .map(PeerEvaluationUser::isEnabled)
                .orElse(false);
        if (!active) {
            throw new DisabledException("This account is deactivated or no longer exists.");
        }
        return this.jwtAuthenticationConverter.convert(jwt);
    }

    /**
     * The {@code userId} claim as {@code JwtProvider} wrote it. The decoder returns a JSON number as a
     * {@code Long}, so any {@code Number} is accepted; anything else names no account and is refused.
     */
    private static Integer readUserId(Jwt jwt) {
        Object claim = jwt.getClaim("userId");
        if (claim instanceof Number number) {
            return number.intValue();
        }
        if (claim instanceof String text) {
            try {
                return Integer.valueOf(text);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

}
