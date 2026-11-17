package pl.minishop.catalog.service;

import org.mapstruct.Mapper;
import pl.minishop.catalog.domain.Product;

@Mapper
interface ProductViewMapper {

  ProductView toView(Product product);
}
