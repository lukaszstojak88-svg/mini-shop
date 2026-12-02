package pl.minishop.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static pl.minishop.catalog.domain.ProductTestData.aProduct;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pl.minishop.catalog.PostgresTestcontainersConfiguration;
import pl.minishop.catalog.domain.InsufficientStockException;
import pl.minishop.catalog.repository.ProductRepository;

/**
 * The reservation must never oversell and never deadlock under parallel requests (test-spec §2).
 * Runs against real PostgreSQL; no test-level transaction, so every call commits on its own.
 */
@SpringBootTest
@Import(PostgresTestcontainersConfiguration.class)
class StockReservationConcurrencyIT {

  private static final int THREADS = 20;
  private static final int INITIAL_STOCK = 10;
  private static final long TIMEOUT_SECONDS = 60;

  @Autowired private StockService stockService;
  @Autowired private ProductRepository productRepository;

  @BeforeEach
  void cleanCatalog() {
    productRepository.deleteAll();
  }

  @Test
  void shouldNeverOversell_whenTwentyThreadsReserveLastTenUnits() throws Exception {
    long productId = saveProduct(INITIAL_STOCK);
    List<StockItem> request = List.of(new StockItem(productId, 1));

    List<Outcome> outcomes = runInParallel(THREADS, () -> reserve(request));

    assertThat(outcomes).filteredOn(outcome -> outcome == Outcome.RESERVED).hasSize(INITIAL_STOCK);
    assertThat(outcomes)
        .filteredOn(outcome -> outcome == Outcome.INSUFFICIENT_STOCK)
        .hasSize(THREADS - INITIAL_STOCK);
    assertThat(stockOf(productId)).isZero();
  }

  @Test
  void shouldNotDeadlock_whenReservationsLockProductsInOppositeOrder() throws Exception {
    long firstId = saveProduct(INITIAL_STOCK * 2);
    long secondId = saveProduct(INITIAL_STOCK * 2);
    List<StockItem> firstThenSecond =
        List.of(new StockItem(firstId, 1), new StockItem(secondId, 1));
    List<StockItem> secondThenFirst =
        List.of(new StockItem(secondId, 1), new StockItem(firstId, 1));
    List<Callable<Outcome>> tasks = new ArrayList<>();
    for (int index = 0; index < THREADS; index++) {
      List<StockItem> request = index % 2 == 0 ? firstThenSecond : secondThenFirst;
      tasks.add(() -> reserve(request));
    }

    List<Outcome> outcomes = runInParallel(tasks);

    assertThat(outcomes).containsOnly(Outcome.RESERVED);
    assertThat(stockOf(firstId)).isEqualTo(INITIAL_STOCK * 2 - THREADS);
    assertThat(stockOf(secondId)).isEqualTo(INITIAL_STOCK * 2 - THREADS);
  }

  private Outcome reserve(List<StockItem> request) {
    try {
      stockService.reserve(request);
      return Outcome.RESERVED;
    } catch (InsufficientStockException ex) {
      return Outcome.INSUFFICIENT_STOCK;
    }
  }

  private static List<Outcome> runInParallel(int count, Callable<Outcome> task) throws Exception {
    return runInParallel(Collections.nCopies(count, task));
  }

  /** Releases all tasks at once through a start gate so that they really overlap. */
  private static List<Outcome> runInParallel(List<Callable<Outcome>> tasks) throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(tasks.size());
    CountDownLatch startGate = new CountDownLatch(1);
    try {
      List<Future<Outcome>> futures = new ArrayList<>();
      for (Callable<Outcome> task : tasks) {
        futures.add(
            executor.submit(() -> {
              startGate.await();
              return task.call();
            }));
      }
      startGate.countDown();
      List<Outcome> outcomes = new ArrayList<>();
      for (Future<Outcome> future : futures) {
        outcomes.add(future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
      }
      return outcomes;
    } finally {
      executor.shutdownNow();
      // Not asserted: a failure here must not mask an exception thrown from the try block.
      executor.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }
  }

  private long saveProduct(int stock) {
    return productRepository.saveAndFlush(aProduct().withStock(stock).build()).getId();
  }

  private int stockOf(long productId) {
    return productRepository.findById(productId).orElseThrow().getStock();
  }

  private enum Outcome {
    RESERVED,
    INSUFFICIENT_STOCK
  }
}
