package pl.minishop.catalog.api;

import org.mapstruct.Mapper;
import pl.minishop.catalog.service.ProductDetails;
import pl.minishop.catalog.service.ProductView;

@Mapper
interface ProductApiMapper {

  ProductDetails toDetails(ProductRequest request);

  ProductResponse toResponse(ProductView view);
}
