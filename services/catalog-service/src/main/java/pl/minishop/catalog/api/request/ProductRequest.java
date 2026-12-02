package pl.minishop.catalog.api.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of POST (create) and PUT (full replacement). {@code version} is required only for PUT – see
 * the {@link Replace} validation group.
 */
public record ProductRequest(
    @NotBlank @Size(max = 120) String name,
    @Size(max = 2000) String description,
    @NotNull
        @DecimalMin(value = "0", inclusive = false)
        @DecimalMax("99999.99")
        @Digits(integer = 5, fraction = 2)
        BigDecimal price,
    @NotNull @PositiveOrZero Integer stock,
    @NotNull(groups = Replace.class) @PositiveOrZero Long version) {

  /** Validation group for constraints that apply only to a full replacement (PUT). */
  public interface Replace {}
}
