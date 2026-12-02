package pl.minishop.catalog.api.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.minishop.catalog.api.mapper.StockApiMapper;
import pl.minishop.catalog.api.request.StockRequest;
import pl.minishop.catalog.api.response.ReservationResponse;
import pl.minishop.catalog.service.StockService;

/** Service-to-service API (role {@code SERVICE}), not exposed through the Ingress. */
@RestController
@RequestMapping("/internal/catalog/stock")
class StockController {

  private final StockService stockService;
  private final StockApiMapper stockApiMapper;

  StockController(StockService stockService, StockApiMapper stockApiMapper) {
    this.stockService = stockService;
    this.stockApiMapper = stockApiMapper;
  }

  @PostMapping("/reservations")
  ReservationResponse reserve(@Valid @RequestBody StockRequest request) {
    return stockApiMapper.toReservation(
        stockService.reserve(stockApiMapper.toStockItems(request.items())));
  }

  @PostMapping("/releases")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void release(@Valid @RequestBody StockRequest request) {
    stockService.release(stockApiMapper.toStockItems(request.items()));
  }
}
