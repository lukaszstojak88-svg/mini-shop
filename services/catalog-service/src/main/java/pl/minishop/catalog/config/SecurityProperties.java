package pl.minishop.catalog.config;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * JWT validation settings (auth-spec §4). The issuer (public Keycloak address, as found in the
 * {@code iss} claim) and the JWKS address (reachable from inside the network) differ, so both are
 * configured separately.
 */
@Validated
@ConfigurationProperties("minishop.security")
public record SecurityProperties(@NotNull URI issuer, @NotNull URI jwkSetUri) {}
