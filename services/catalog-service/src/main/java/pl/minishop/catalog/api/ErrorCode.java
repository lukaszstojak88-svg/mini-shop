package pl.minishop.catalog.api;

/**
 * Values of the {@code code} property of Problem Details responses (backend-spec §5). Public
 * because the security handlers in {@code config} report {@link #UNAUTHORIZED} and {@link
 * #FORBIDDEN}.
 */
public enum ErrorCode {
  VALIDATION_ERROR,
  PRODUCT_NOT_FOUND,
  PRODUCT_VERSION_CONFLICT,
  INSUFFICIENT_STOCK,
  UNAUTHORIZED,
  FORBIDDEN,
  INTERNAL_ERROR
}
