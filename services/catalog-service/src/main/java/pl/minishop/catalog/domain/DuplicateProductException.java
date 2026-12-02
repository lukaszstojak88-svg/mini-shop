package pl.minishop.catalog.domain;

/** A stock request lists the same product more than once. */
public class DuplicateProductException extends RuntimeException {

  public DuplicateProductException(long productId) {
    super("Product " + productId + " is listed more than once");
  }
}
