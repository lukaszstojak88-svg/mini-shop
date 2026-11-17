package pl.minishop.catalog.api;

/** Values of the {@code code} property of Problem Details responses (backend-spec §5). */
enum ErrorCode {
  VALIDATION_ERROR,
  PRODUCT_NOT_FOUND,
  PRODUCT_VERSION_CONFLICT,
  INTERNAL_ERROR
}
