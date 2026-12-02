package pl.minishop.catalog.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.minishop.catalog.domain.DuplicateProductException;
import pl.minishop.catalog.domain.InsufficientStockException;
import pl.minishop.catalog.domain.Product;
import pl.minishop.catalog.domain.ProductNotFoundException;
import pl.minishop.catalog.domain.UnavailableItem;
import pl.minishop.catalog.repository.ProductRepository;

/**
 * Atomic, all-or-nothing stock changes. Items are processed in ascending {@code productId} order so
 * that concurrent requests lock rows in the same order and cannot deadlock. Any exception rolls the
 * whole transaction back.
 */
@Service
public class StockService {

  private final ProductRepository productRepository;

  StockService(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  /**
   * Decreases stock of every item or of none.
   *
   * @return product snapshots sorted by ascending {@code productId}
   * @throws ProductNotFoundException when a product does not exist (takes precedence over stock)
   * @throws InsufficientStockException listing all products with too little stock
   */
  @Transactional
  public List<ReservedItem> reserve(List<StockItem> items) {
    List<StockItem> ordered = orderedWithoutDuplicates(items);
    List<UnavailableItem> unavailable = new ArrayList<>();
    for (StockItem item : ordered) {
      if (productRepository.decreaseStock(item.productId(), item.quantity()) == 0) {
        unavailable.add(describeShortage(item));
      }
    }
    if (!unavailable.isEmpty()) {
      throw new InsufficientStockException(unavailable);
    }
    return snapshot(ordered);
  }

  /**
   * Increases stock of every item.
   *
   * @throws ProductNotFoundException when a product does not exist; nothing is released then
   */
  @Transactional
  public void release(List<StockItem> items) {
    for (StockItem item : orderedWithoutDuplicates(items)) {
      if (productRepository.increaseStock(item.productId(), item.quantity()) == 0) {
        throw new ProductNotFoundException(item.productId());
      }
    }
  }

  private UnavailableItem describeShortage(StockItem item) {
    Product product =
        productRepository
            .findById(item.productId())
            .orElseThrow(() -> new ProductNotFoundException(item.productId()));
    return new UnavailableItem(item.productId(), item.quantity(), product.getStock());
  }

  private List<ReservedItem> snapshot(List<StockItem> ordered) {
    List<Long> productIds = ordered.stream().map(StockItem::productId).toList();
    Map<Long, Product> products =
        productRepository.findAllById(productIds).stream()
            .collect(Collectors.toMap(Product::getId, Function.identity()));
    return ordered.stream()
        .map(item -> toReservedItem(products.get(item.productId()), item))
        .toList();
  }

  private static ReservedItem toReservedItem(Product product, StockItem item) {
    return new ReservedItem(
        item.productId(), product.getName(), product.getPrice(), item.quantity());
  }

  private static List<StockItem> orderedWithoutDuplicates(List<StockItem> items) {
    Set<Long> seen = new HashSet<>();
    for (StockItem item : items) {
      if (!seen.add(item.productId())) {
        throw new DuplicateProductException(item.productId());
      }
    }
    return items.stream().sorted(Comparator.comparingLong(StockItem::productId)).toList();
  }
}
