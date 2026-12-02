package pl.minishop.catalog.api.controller;

import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pl.minishop.catalog.api.mapper.ProductApiMapper;
import pl.minishop.catalog.api.request.ProductPageRequests;
import pl.minishop.catalog.api.request.ProductRequest;
import pl.minishop.catalog.api.response.PageResponse;
import pl.minishop.catalog.api.response.ProductResponse;
import pl.minishop.catalog.service.ProductService;
import pl.minishop.catalog.service.ProductView;

@RestController
@RequestMapping("/api/catalog/products")
class ProductController {

  private final ProductService productService;
  private final ProductApiMapper productApiMapper;

  ProductController(ProductService productService, ProductApiMapper productApiMapper) {
    this.productService = productService;
    this.productApiMapper = productApiMapper;
  }

  @GetMapping
  PageResponse<ProductResponse> list(
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = ProductPageRequests.DEFAULT_PAGE) int page,
      @RequestParam(defaultValue = ProductPageRequests.DEFAULT_SIZE) int size,
      @RequestParam(required = false) String sort) {
    return PageResponse.from(
        productService.findPage(q, ProductPageRequests.of(page, size, sort)),
        productApiMapper::toResponse);
  }

  @GetMapping("/{id}")
  ProductResponse get(@PathVariable long id) {
    return productApiMapper.toResponse(productService.findById(id));
  }

  @PostMapping
  ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
    ProductView created = productService.create(productApiMapper.toDetails(request));
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(productApiMapper.toResponse(created));
  }

  @PutMapping("/{id}")
  ProductResponse replace(
      @PathVariable long id,
      @Validated({Default.class, ProductRequest.Replace.class}) @RequestBody
          ProductRequest request) {
    return productApiMapper.toResponse(
        productService.replace(id, productApiMapper.toDetails(request), request.version()));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable long id) {
    productService.delete(id);
  }
}
