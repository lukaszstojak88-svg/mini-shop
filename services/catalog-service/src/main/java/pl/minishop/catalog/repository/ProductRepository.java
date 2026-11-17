package pl.minishop.catalog.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.minishop.catalog.domain.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

  /**
   * Case-insensitive LIKE on the product name.
   *
   * @param lowerCasePattern lower-case LIKE pattern; {@code %}, {@code _} and {@code \} that should
   *     match literally must be escaped with {@code \}
   */
  @Query("select p from Product p where lower(p.name) like :pattern escape '\\'")
  Page<Product> findByLowerCaseNameLike(
      @Param("pattern") String lowerCasePattern, Pageable pageable);
}
