package pl.minishop.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static pl.minishop.catalog.domain.ProductTestData.aProduct;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import pl.minishop.catalog.domain.Product;
import pl.minishop.catalog.domain.ProductNotFoundException;
import pl.minishop.catalog.domain.ProductVersionConflictException;
import pl.minishop.catalog.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

  private static final long PRODUCT_ID = 7L;
  private static final Pageable FIRST_PAGE = PageRequest.of(0, 12);
  private static final ProductDetails NEW_DETAILS =
      new ProductDetails("Wireless mouse", "Silent click", new BigDecimal("129.00"), 40);

  @Mock private ProductRepository productRepository;

  private ProductService productService() {
    return new ProductService(productRepository, Mappers.getMapper(ProductViewMapper.class));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = "   ")
  void shouldListAllProducts_whenQueryIsBlank(String query) {
    when(productRepository.findAll(FIRST_PAGE)).thenReturn(pageOf(aProduct().build()));

    Page<ProductView> result = productService().findPage(query, FIRST_PAGE);

    assertThat(result.getContent())
        .extracting(ProductView::name)
        .containsExactly("Bluetooth headphones");
    verify(productRepository, never()).findByLowerCaseNameLike(any(), any());
  }

  @ParameterizedTest
  @CsvSource({"'  Mouse ', %mouse%", "50%, %50\\%%", "usb_c, %usb\\_c%", "a\\b, %a\\\\b%"})
  void shouldSearchWithEscapedLowerCasePattern_whenQueryIsGiven(String query, String pattern) {
    when(productRepository.findByLowerCaseNameLike(pattern, FIRST_PAGE))
        .thenReturn(pageOf(aProduct().build()));

    Page<ProductView> result = productService().findPage(query, FIRST_PAGE);

    assertThat(result.getTotalElements()).isEqualTo(1);
  }

  @Test
  void shouldReturnView_whenProductExists() {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(aProduct().build()));

    ProductView view = productService().findById(PRODUCT_ID);

    assertThat(view.name()).isEqualTo("Bluetooth headphones");
    assertThat(view.price()).isEqualByComparingTo("249.00");
  }

  @Test
  void shouldThrowNotFound_whenProductDoesNotExist() {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService().findById(PRODUCT_ID))
        .isInstanceOf(ProductNotFoundException.class)
        .hasMessageContaining("7");
  }

  @Test
  void shouldSaveNewProduct_whenCreating() {
    when(productRepository.saveAndFlush(any(Product.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ProductView view = productService().create(NEW_DETAILS);

    assertThat(view.name()).isEqualTo("Wireless mouse");
    assertThat(view.description()).isEqualTo("Silent click");
    assertThat(view.price()).isEqualByComparingTo("129.00");
    assertThat(view.stock()).isEqualTo(40);
  }

  @Test
  void shouldReplaceDetails_whenVersionMatches() {
    Product existing = aProduct().build();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(existing));
    when(productRepository.saveAndFlush(existing)).thenReturn(existing);

    ProductView view = productService().replace(PRODUCT_ID, NEW_DETAILS, existing.getVersion());

    assertThat(view.name()).isEqualTo("Wireless mouse");
    assertThat(view.stock()).isEqualTo(40);
  }

  @Test
  void shouldRejectReplacement_whenVersionIsStale() {
    Product existing = aProduct().build();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(existing));

    assertThatThrownBy(
            () -> productService().replace(PRODUCT_ID, NEW_DETAILS, existing.getVersion() + 1))
        .isInstanceOf(ProductVersionConflictException.class);
    verify(productRepository, never()).saveAndFlush(any());
    assertThat(existing.getName()).isEqualTo("Bluetooth headphones");
  }

  @Test
  void shouldThrowNotFound_whenReplacingMissingProduct() {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService().replace(PRODUCT_ID, NEW_DETAILS, 0))
        .isInstanceOf(ProductNotFoundException.class);
  }

  @Test
  void shouldDeleteProduct_whenItExists() {
    Product existing = aProduct().build();
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(existing));

    productService().delete(PRODUCT_ID);

    verify(productRepository).delete(existing);
  }

  @Test
  void shouldThrowNotFound_whenDeletingMissingProduct() {
    when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService().delete(PRODUCT_ID))
        .isInstanceOf(ProductNotFoundException.class);
    verify(productRepository, never()).delete(any());
  }

  private static Page<Product> pageOf(Product... products) {
    return new PageImpl<>(List.of(products), FIRST_PAGE, products.length);
  }
}
