package pl.minishop.catalog.domain;

/** The product was modified by someone else since the client read it (optimistic locking). */
public class ProductVersionConflictException extends RuntimeException {

  public ProductVersionConflictException(long productId) {
    super("Product " + productId + " was modified by someone else; reload it and try again");
  }
}
