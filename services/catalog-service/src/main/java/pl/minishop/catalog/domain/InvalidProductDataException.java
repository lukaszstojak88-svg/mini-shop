package pl.minishop.catalog.domain;

/** Product data violates a domain invariant (normally caught earlier by request validation). */
public class InvalidProductDataException extends IllegalArgumentException {

  public InvalidProductDataException(String message) {
    super(message);
  }
}
