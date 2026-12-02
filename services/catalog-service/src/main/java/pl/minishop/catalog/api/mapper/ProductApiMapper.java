package pl.minishop.catalog.api.mapper;

import org.mapstruct.Mapper;
import pl.minishop.catalog.api.request.ProductRequest;
import pl.minishop.catalog.api.response.ProductResponse;
import pl.minishop.catalog.service.ProductDetails;
import pl.minishop.catalog.service.ProductView;

@Mapper
public interface ProductApiMapper {

  ProductDetails toDetails(ProductRequest request);

  ProductResponse toResponse(ProductView view);
}
