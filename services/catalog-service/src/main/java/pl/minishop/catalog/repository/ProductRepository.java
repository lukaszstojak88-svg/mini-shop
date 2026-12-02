package pl.minishop.catalog.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

  /**
   * Atomically decreases stock when enough is available. Bumps {@code version} so that optimistic
   * writers notice the change. Clears the persistence context so later reads see the new values.
   *
   * @return 1 when the stock was decreased, 0 when the product is missing or stock is too low
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE product SET stock = stock - :quantity, version = version + 1, updated_at = now()
          WHERE id = :id AND stock >= :quantity
          """,
      nativeQuery = true)
  int decreaseStock(@Param("id") long id, @Param("quantity") int quantity);

  /**
   * Increases stock; same side effects as {@link #decreaseStock}.
   *
   * @return 1 when the stock was increased, 0 when the product is missing
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE product SET stock = stock + :quantity, version = version + 1, updated_at = now()
          WHERE id = :id
          """,
      nativeQuery = true)
  int increaseStock(@Param("id") long id, @Param("quantity") int quantity);
}
