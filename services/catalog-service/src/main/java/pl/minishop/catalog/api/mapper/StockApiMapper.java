package pl.minishop.catalog.api.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import pl.minishop.catalog.api.request.StockItemRequest;
import pl.minishop.catalog.api.response.ReservationResponse;
import pl.minishop.catalog.api.response.ReservedItemResponse;
import pl.minishop.catalog.service.ReservedItem;
import pl.minishop.catalog.service.StockItem;

@Mapper
public interface StockApiMapper {

  StockItem toStockItem(StockItemRequest request);

  List<StockItem> toStockItems(List<StockItemRequest> requests);

  ReservedItemResponse toResponse(ReservedItem item);

  List<ReservedItemResponse> toResponses(List<ReservedItem> items);

  default ReservationResponse toReservation(List<ReservedItem> items) {
    return new ReservationResponse(toResponses(items));
  }
}
