package pl.minishop.catalog.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakRealmRoleConverterTest {

  private final KeycloakRealmRoleConverter converter = new KeycloakRealmRoleConverter();

  @Test
  void shouldMapRealmRolesToRoleAuthorities() {
    Jwt jwt = jwtWithClaim("realm_access", Map.of("roles", List.of("ADMIN", "USER")));

    AbstractAuthenticationToken authentication = converter.convert(jwt);

    assertThat(authorityNames(authentication)).containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
  }

  @Test
  void shouldNameAuthenticationBySubject() {
    Jwt jwt = jwtWithClaim("realm_access", Map.of("roles", List.of("USER")));

    assertThat(converter.convert(jwt).getName()).isEqualTo("user-123");
  }

  @Test
  void shouldGrantNoAuthorities_whenRealmAccessClaimIsMissing() {
    Jwt jwt = jwtWithClaim("preferred_username", "alice");

    assertThat(authorityNames(converter.convert(jwt))).isEmpty();
  }

  @Test
  void shouldGrantNoAuthorities_whenRolesAreMissing() {
    Jwt jwt = jwtWithClaim("realm_access", Map.of());

    assertThat(authorityNames(converter.convert(jwt))).isEmpty();
  }

  @Test
  void shouldGrantNoAuthorities_whenRealmAccessIsNotAnObject() {
    Jwt jwt = jwtWithClaim("realm_access", "ADMIN");

    assertThat(authorityNames(converter.convert(jwt))).isEmpty();
  }

  @Test
  void shouldGrantNoAuthorities_whenRolesIsNotAList() {
    Jwt jwt = jwtWithClaim("realm_access", Map.of("roles", "ADMIN"));

    assertThat(authorityNames(converter.convert(jwt))).isEmpty();
  }

  @Test
  void shouldIgnoreRolesThatAreNotStrings() {
    Jwt jwt = jwtWithClaim("realm_access", Map.of("roles", List.of("ADMIN", 7)));

    assertThat(authorityNames(converter.convert(jwt))).containsExactly("ROLE_ADMIN");
  }

  private static List<String> authorityNames(AbstractAuthenticationToken authentication) {
    return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
  }

  private static Jwt jwtWithClaim(String name, Object value) {
    return Jwt.withTokenValue("token")
        .header("alg", "none")
        .subject("user-123")
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(60))
        .claim(name, value)
        .build();
  }
}
