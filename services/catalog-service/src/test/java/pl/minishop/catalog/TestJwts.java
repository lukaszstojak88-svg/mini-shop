package pl.minishop.catalog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

/** Mock authentication for the roles of auth-spec §2; Keycloak is not started in tests. */
public final class TestJwts {

  private TestJwts() {}

  public static JwtRequestPostProcessor asAdmin() {
    return withRole("ADMIN");
  }

  public static JwtRequestPostProcessor asUser() {
    return withRole("USER");
  }

  public static JwtRequestPostProcessor asService() {
    return withRole("SERVICE");
  }

  private static JwtRequestPostProcessor withRole(String role) {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
  }
}
