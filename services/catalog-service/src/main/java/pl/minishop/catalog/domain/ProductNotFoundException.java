package pl.minishop.catalog.domain;

public class ProductNotFoundException extends RuntimeException {

  public ProductNotFoundException(long productId) {
    super("Product " + productId + " not found");
  }
}
