package team.projectpulse.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import team.projectpulse.student.Student;
import team.projectpulse.user.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

/**
 * FR-SEC-active-account: a deactivated account is denied access "regardless of otherwise-valid credentials". These
 * tests hand the converter a token whose signature and expiry are already accepted and check that the account's
 * persisted status, not the token, decides.
 */
@ExtendWith(MockitoExtension.class)
class ActiveAccountJwtAuthenticationConverterTest {

    @Mock
    UserRepository userRepository;

    ActiveAccountJwtAuthenticationConverter converter;

    @BeforeEach
    void setUp() {
        // The same authorities mapping SecurityConfiguration registers, so the active case checks real output.
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("authorities");
        authorities.setAuthorityPrefix("");
        JwtAuthenticationConverter delegate = new JwtAuthenticationConverter();
        delegate.setJwtGrantedAuthoritiesConverter(authorities);
        this.converter = new ActiveAccountJwtAuthenticationConverter(delegate, this.userRepository);
    }

    @Test
    void testActiveAccountIsAuthenticatedWithItsTokenAuthorities() {
        // Given
        given(this.userRepository.findById(4)).willReturn(Optional.of(student(true)));

        // When
        AbstractAuthenticationToken authentication = this.converter.convert(token(4L));

        // Then: the role comes from the token's authorities claim (Spring Security also adds its own FACTOR_BEARER)
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority).contains("ROLE_student");
    }

    @Test
    void testDeactivatedAccountIsRefusedDespiteAValidToken() {
        // Given: the token was issued while she was active; the account has since been deactivated
        given(this.userRepository.findById(4)).willReturn(Optional.of(student(false)));

        // When and then
        assertThatThrownBy(() -> this.converter.convert(token(4L))).isInstanceOf(DisabledException.class);
    }

    @Test
    void testAccountThatNoLongerExistsIsRefused() {
        // Given: a student who was deleted (UC-STU-delete-student) after her token was issued
        given(this.userRepository.findById(4)).willReturn(Optional.empty());

        // When and then
        assertThatThrownBy(() -> this.converter.convert(token(4L))).isInstanceOf(DisabledException.class);
    }

    @Test
    void testTokenWithoutAUserIdIsRefused() {
        // Given
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256").subject("j.smith@abc.edu").claim("authorities", "ROLE_student").build();

        // When and then
        assertThatThrownBy(() -> this.converter.convert(jwt)).isInstanceOf(DisabledException.class);
    }

    private static Jwt token(Object userId) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("j.smith@abc.edu")
                .claim("userId", userId)
                .claim("authorities", "ROLE_student")
                .build();
    }

    private static Student student(boolean enabled) {
        return new Student("j.smith@abc.edu", "John", "Smith", "j.smith@abc.edu", "123456", enabled, "student");
    }

}
