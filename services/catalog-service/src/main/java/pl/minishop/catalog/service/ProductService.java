package pl.minishop.catalog.service;

import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.minishop.catalog.domain.Product;
import pl.minishop.catalog.domain.ProductNotFoundException;
import pl.minishop.catalog.domain.ProductVersionConflictException;
import pl.minishop.catalog.repository.ProductRepository;

@Service
public class ProductService {

  private static final String LIKE_ESCAPE = "\\";

  private final ProductRepository productRepository;
  private final ProductViewMapper productViewMapper;

  ProductService(ProductRepository productRepository, ProductViewMapper productViewMapper) {
    this.productRepository = productRepository;
    this.productViewMapper = productViewMapper;
  }

  /** Lists products; a blank {@code nameQuery} means no filter. */
  @Transactional(readOnly = true)
  public Page<ProductView> findPage(String nameQuery, Pageable pageable) {
    Page<Product> products =
        isBlank(nameQuery)
            ? productRepository.findAll(pageable)
            : productRepository.findByLowerCaseNameLike(containsPattern(nameQuery), pageable);
    return products.map(productViewMapper::toView);
  }

  @Transactional(readOnly = true)
  public ProductView findById(long productId) {
    return productViewMapper.toView(findExisting(productId));
  }

  @Transactional
  public ProductView create(ProductDetails details) {
    Product product =
        new Product(details.name(), details.description(), details.price(), details.stock());
    // Flush so that database-generated values (timestamps) are part of the returned view.
    return productViewMapper.toView(productRepository.saveAndFlush(product));
  }

  /**
   * Replaces all editable data of the product.
   *
   * @param expectedVersion version the client has read; a different current version means a
   *     conflicting change in the meantime
   */
  @Transactional
  public ProductView replace(long productId, ProductDetails details, long expectedVersion) {
    Product product = findExisting(productId);
    if (product.getVersion() != expectedVersion) {
      throw new ProductVersionConflictException(productId);
    }
    product.replaceDetails(details.name(), details.description(), details.price(), details.stock());
    return productViewMapper.toView(productRepository.saveAndFlush(product));
  }

  @Transactional
  public void delete(long productId) {
    productRepository.delete(findExisting(productId));
  }

  private Product findExisting(long productId) {
    return productRepository
        .findById(productId)
        .orElseThrow(() -> new ProductNotFoundException(productId));
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private static String containsPattern(String nameQuery) {
    String escaped =
        nameQuery
            .trim()
            .toLowerCase(Locale.ROOT)
            .replace(LIKE_ESCAPE, LIKE_ESCAPE + LIKE_ESCAPE)
            .replace("%", LIKE_ESCAPE + "%")
            .replace("_", LIKE_ESCAPE + "_");
    return "%" + escaped + "%";
  }
}
