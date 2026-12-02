package pl.minishop.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static pl.minishop.catalog.domain.ProductTestData.aProduct;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.minishop.catalog.domain.DuplicateProductException;
import pl.minishop.catalog.domain.InsufficientStockException;
import pl.minishop.catalog.domain.Product;
import pl.minishop.catalog.domain.ProductNotFoundException;
import pl.minishop.catalog.domain.UnavailableItem;
import pl.minishop.catalog.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

  @Mock private ProductRepository productRepository;

  private StockService stockService() {
    return new StockService(productRepository);
  }

  @Test
  void shouldReturnSnapshotSortedByProductId_whenAllItemsAreAvailable() {
    when(productRepository.decreaseStock(anyLong(), anyInt())).thenReturn(1);
    Product first = productWithId(1L, "Mouse", "129.00", 8);
    Product second = productWithId(5L, "Keyboard", "299.50", 3);
    when(productRepository.findAllById(List.of(1L, 5L))).thenReturn(List.of(second, first));

    List<ReservedItem> reserved =
        stockService().reserve(List.of(new StockItem(5L, 2), new StockItem(1L, 1)));

    assertThat(reserved)
        .containsExactly(
            new ReservedItem(1L, "Mouse", new BigDecimal("129.00"), 1),
            new ReservedItem(5L, "Keyboard", new BigDecimal("299.50"), 2));
  }

  @Test
  void shouldDecreaseStockInAscendingProductIdOrder() {
    when(productRepository.decreaseStock(anyLong(), anyInt())).thenReturn(1);
    when(productRepository.findAllById(List.of(2L, 7L, 9L)))
        .thenReturn(
            List.of(
                productWithId(2L, "A", "1.00", 1),
                productWithId(7L, "B", "1.00", 1),
                productWithId(9L, "C", "1.00", 1)));

    stockService()
        .reserve(List.of(new StockItem(9L, 1), new StockItem(2L, 1), new StockItem(7L, 1)));

    InOrder inOrder = inOrder(productRepository);
    inOrder.verify(productRepository).decreaseStock(2L, 1);
    inOrder.verify(productRepository).decreaseStock(7L, 1);
    inOrder.verify(productRepository).decreaseStock(9L, 1);
  }

  @Test
  void shouldListAllUnavailableItemsWithCurrentStock_whenStockIsInsufficient() {
    when(productRepository.decreaseStock(1L, 5)).thenReturn(0);
    when(productRepository.decreaseStock(2L, 1)).thenReturn(1);
    when(productRepository.decreaseStock(3L, 4)).thenReturn(0);
    when(productRepository.findById(1L)).thenReturn(Optional.of(productWithId(1L, "A", "1.00", 2)));
    when(productRepository.findById(3L)).thenReturn(Optional.of(productWithId(3L, "C", "1.00", 0)));
    List<StockItem> items =
        List.of(new StockItem(3L, 4), new StockItem(1L, 5), new StockItem(2L, 1));

    assertThatThrownBy(() -> stockService().reserve(items))
        .isInstanceOfSatisfying(
            InsufficientStockException.class,
            ex ->
                assertThat(ex.getUnavailable())
                    .containsExactly(new UnavailableItem(1L, 5, 2), new UnavailableItem(3L, 4, 0)));
  }

  @Test
  void shouldThrowNotFoundImmediately_whenReservedProductDoesNotExist() {
    when(productRepository.decreaseStock(1L, 1)).thenReturn(0);
    when(productRepository.findById(1L)).thenReturn(Optional.empty());
    List<StockItem> items = List.of(new StockItem(1L, 1), new StockItem(2L, 1));

    assertThatThrownBy(() -> stockService().reserve(items))
        .isInstanceOf(ProductNotFoundException.class);
    verify(productRepository, never()).decreaseStock(2L, 1);
  }

  @Test
  void shouldPreferNotFoundOverInsufficientStock() {
    when(productRepository.decreaseStock(1L, 5)).thenReturn(0);
    when(productRepository.decreaseStock(2L, 1)).thenReturn(0);
    when(productRepository.findById(1L)).thenReturn(Optional.of(productWithId(1L, "A", "1.00", 2)));
    when(productRepository.findById(2L)).thenReturn(Optional.empty());
    List<StockItem> items = List.of(new StockItem(1L, 5), new StockItem(2L, 1));

    assertThatThrownBy(() -> stockService().reserve(items))
        .isInstanceOf(ProductNotFoundException.class);
  }

  @Test
  void shouldRejectDuplicateProducts_beforeAnyUpdate_whenReserving() {
    List<StockItem> items =
        List.of(new StockItem(1L, 1), new StockItem(2L, 1), new StockItem(1L, 3));

    assertThatThrownBy(() -> stockService().reserve(items))
        .isInstanceOf(DuplicateProductException.class);
    verifyNoInteractions(productRepository);
  }

  @Test
  void shouldIncreaseStockInAscendingProductIdOrder_whenReleasing() {
    when(productRepository.increaseStock(anyLong(), anyInt())).thenReturn(1);

    stockService().release(List.of(new StockItem(8L, 2), new StockItem(3L, 4)));

    InOrder inOrder = inOrder(productRepository);
    inOrder.verify(productRepository).increaseStock(3L, 4);
    inOrder.verify(productRepository).increaseStock(8L, 2);
  }

  @Test
  void shouldThrowNotFound_whenReleasedProductDoesNotExist() {
    when(productRepository.increaseStock(1L, 1)).thenReturn(1);
    when(productRepository.increaseStock(2L, 1)).thenReturn(0);
    List<StockItem> items = List.of(new StockItem(2L, 1), new StockItem(1L, 1));

    assertThatThrownBy(() -> stockService().release(items))
        .isInstanceOf(ProductNotFoundException.class)
        .hasMessageContaining("2");
  }

  @Test
  void shouldRejectDuplicateProducts_beforeAnyUpdate_whenReleasing() {
    List<StockItem> items = List.of(new StockItem(1L, 1), new StockItem(1L, 1));

    assertThatThrownBy(() -> stockService().release(items))
        .isInstanceOf(DuplicateProductException.class);
    verifyNoInteractions(productRepository);
  }

  private static Product productWithId(long id, String name, String price, int stock) {
    Product product = aProduct().withName(name).withPrice(price).withStock(stock).build();
    ReflectionTestUtils.setField(product, "id", id);
    return product;
  }
}
