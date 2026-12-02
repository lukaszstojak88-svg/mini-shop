package pl.minishop.catalog.config;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.json.JsonMapper;

/** Resource-server security for the catalog (auth-spec §4). */
@Configuration
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

  private static final String PRODUCTS = "/api/catalog/products/**";
  private static final String ADMIN = "ADMIN";
  private static final String SERVICE = "SERVICE";
  private static final Profiles DEV_PROFILE = Profiles.of("dev");

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http, Environment environment, JsonMapper jsonMapper) throws Exception {
    boolean devProfile = environment.acceptsProfiles(DEV_PROFILE);
    SecurityProblemWriter problemWriter = new SecurityProblemWriter(jsonMapper);
    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(requests -> {
          requests.requestMatchers(HttpMethod.GET, PRODUCTS).permitAll();
          requests.requestMatchers(HttpMethod.POST, PRODUCTS).hasRole(ADMIN);
          requests.requestMatchers(HttpMethod.PUT, PRODUCTS).hasRole(ADMIN);
          requests.requestMatchers(HttpMethod.DELETE, PRODUCTS).hasRole(ADMIN);
          requests.requestMatchers("/internal/catalog/**").hasRole(SERVICE);
          requests.requestMatchers("/actuator/health/**", "/actuator/info").permitAll();
          if (devProfile) {
            requests.requestMatchers("/v3/api-docs/**", "/swagger-ui/**").permitAll();
          }
          // Container error forwards (/error) must not be turned into 401/403.
          requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
          requests.anyRequest().denyAll();
        })
        .oauth2ResourceServer(oauth2 ->
            oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(new KeycloakRealmRoleConverter()))
                .authenticationEntryPoint(new ProblemDetailsAuthenticationEntryPoint(problemWriter))
                .accessDeniedHandler(new ProblemDetailsAccessDeniedHandler(problemWriter)));
    return http.build();
  }

  /**
   * Built explicitly instead of {@code issuer-uri}: the {@code iss} claim holds the public Keycloak
   * address while the keys are fetched from an internal one (auth-spec §4).
   */
  @Bean
  JwtDecoder jwtDecoder(SecurityProperties properties) {
    NimbusJwtDecoder decoder =
        NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri().toString()).build();
    decoder.setJwtValidator(jwtValidator(properties.issuer().toString()));
    return decoder;
  }

  static OAuth2TokenValidator<Jwt> jwtValidator(String issuer) {
    return JwtValidators.createDefaultWithIssuer(issuer);
  }
}
