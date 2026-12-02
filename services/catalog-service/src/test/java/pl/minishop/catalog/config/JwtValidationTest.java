package pl.minishop.catalog.config;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Real token validation (signature, {@code iss}, {@code exp}) against test-signed RSA tokens and
 * the production validator; Keycloak is not started (test-spec §4).
 */
@WebMvcTest(JwtValidationTest.ProbeController.class)
@Import({
  SecurityConfig.class,
  JwtValidationTest.TestDecoderConfiguration.class,
  JwtValidationTest.ProbeController.class
})
class JwtValidationTest {

  private static final String ISSUER = "http://localhost:8081/realms/minishop";
  private static final String ADMIN_ENDPOINT = "/api/catalog/products";

  private static KeyPair signingKeys;

  @Autowired private MockMvc mockMvc;

  @BeforeAll
  static void generateKeys() throws NoSuchAlgorithmException {
    signingKeys = generateKeyPair();
  }

  @Test
  void shouldAcceptToken_whenSignatureIssuerAndExpiryAreValid() throws Exception {
    String token = token(signingKeys, ISSUER, Instant.now().plusSeconds(300));

    mockMvc.perform(authorizedPost(token)).andExpect(status().isOk());
  }

  @Test
  void shouldRejectToken_whenIssuerIsWrong() throws Exception {
    String token = token(signingKeys, "http://evil.example/realms/minishop", future());

    expectUnauthorized(mockMvc.perform(authorizedPost(token)), token);
  }

  @Test
  void shouldRejectToken_whenExpired() throws Exception {
    String token = token(signingKeys, ISSUER, Instant.now().minusSeconds(300));

    expectUnauthorized(mockMvc.perform(authorizedPost(token)), token);
  }

  @Test
  void shouldRejectToken_whenSignedWithAnotherKey() throws Exception {
    String token = token(generateKeyPair(), ISSUER, future());

    expectUnauthorized(mockMvc.perform(authorizedPost(token)), token);
  }

  @Test
  void shouldRejectToken_whenMalformed() throws Exception {
    expectUnauthorized(mockMvc.perform(authorizedPost("not-a-jwt")), "not-a-jwt");
  }

  private static void expectUnauthorized(ResultActions result, String token) throws Exception {
    result
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer")))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value(ADMIN_ENDPOINT))
        .andExpect(content().string(not(containsString(token))));
  }

  private static MockHttpServletRequestBuilder authorizedPost(String token) {
    return post(ADMIN_ENDPOINT).header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
  }

  private static Instant future() {
    return Instant.now().plusSeconds(300);
  }

  private static KeyPair generateKeyPair() throws NoSuchAlgorithmException {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    return generator.generateKeyPair();
  }

  private static String token(KeyPair keys, String issuer, Instant expiresAt) throws JOSEException {
    JWTClaimsSet claims =
        new JWTClaimsSet.Builder()
            .issuer(issuer)
            .subject("admin-1")
            .issueTime(new Date())
            .expirationTime(Date.from(expiresAt))
            .claim("realm_access", Map.of("roles", List.of("ADMIN")))
            .build();
    SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
    jwt.sign(new RSASSASigner((RSAPrivateKey) keys.getPrivate()));
    return jwt.serialize();
  }

  /** Stands in for the product endpoints, which live in another package. */
  @RestController
  static class ProbeController {
    @PostMapping(ADMIN_ENDPOINT)
    void create() {
      // Reached only when security lets the request through.
    }
  }

  @TestConfiguration
  static class TestDecoderConfiguration {

    @Bean
    @Primary
    JwtDecoder testJwtDecoder() {
      NimbusJwtDecoder decoder =
          NimbusJwtDecoder.withPublicKey((RSAPublicKey) signingKeys.getPublic()).build();
      decoder.setJwtValidator(SecurityConfig.jwtValidator(ISSUER));
      return decoder;
    }
  }
}
