package ma.enset.sd.examen.customer;

import ma.enset.sd.examen.customer.security.JwtAuthConverter;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthConverterTest {

    private final JwtAuthConverter converter = new JwtAuthConverter();

    @Test
    void shouldMapKeycloakRealmRolesToSpringAuthorities() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("sub", "123")
                .claim("preferred_username", "admin")
                .claim("realm_access", Map.of("roles", List.of("ADMIN", "USER", "offline_access")))
                .claim("scope", "openid profile email")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        assertThat(authentication.getName()).isEqualTo("admin");
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_ADMIN", "ROLE_USER", "ROLE_OFFLINE_ACCESS", "SCOPE_openid", "SCOPE_profile", "SCOPE_email");
    }

    @Test
    void shouldFallbackToSubjectWhenUsernameMissing() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("sub", "subject-123")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        assertThat(converter.convert(jwt).getName()).isEqualTo("subject-123");
    }
}
