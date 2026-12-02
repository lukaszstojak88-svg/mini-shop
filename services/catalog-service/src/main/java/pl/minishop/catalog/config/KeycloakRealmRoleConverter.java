package pl.minishop.catalog.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Maps Keycloak realm roles ({@code realm_access.roles}) to {@code ROLE_<ROLE>} authorities. A
 * missing or malformed claim yields no authorities instead of an error, so the request is simply
 * not authorized.
 */
class KeycloakRealmRoleConverter implements Converter<Jwt, AbstractAuthenticationToken> {

  private static final String REALM_ACCESS_CLAIM = "realm_access";
  private static final String ROLES_KEY = "roles";
  private static final String ROLE_PREFIX = "ROLE_";

  @Override
  public AbstractAuthenticationToken convert(Jwt jwt) {
    return new JwtAuthenticationToken(jwt, extractAuthorities(jwt), jwt.getSubject());
  }

  private static List<GrantedAuthority> extractAuthorities(Jwt jwt) {
    if (jwt.getClaim(REALM_ACCESS_CLAIM) instanceof Map<?, ?> realmAccess
        && realmAccess.get(ROLES_KEY) instanceof Collection<?> roles) {
      return roles.stream()
          .filter(String.class::isInstance)
          .<GrantedAuthority>map(role -> new SimpleGrantedAuthority(ROLE_PREFIX + role))
          .toList();
    }
    return List.of();
  }
}
