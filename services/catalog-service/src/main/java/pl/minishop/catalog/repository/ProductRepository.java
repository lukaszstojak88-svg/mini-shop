package pl.minishop.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.minishop.catalog.domain.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {}
