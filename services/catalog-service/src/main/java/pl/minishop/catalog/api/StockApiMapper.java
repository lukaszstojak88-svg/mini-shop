package pl.minishop.catalog.api;

import java.util.List;
import org.mapstruct.Mapper;
import pl.minishop.catalog.service.ReservedItem;
import pl.minishop.catalog.service.StockItem;

@Mapper
interface StockApiMapper {

  StockItem toStockItem(StockItemRequest request);

  List<StockItem> toStockItems(List<StockItemRequest> requests);

  ReservedItemResponse toResponse(ReservedItem item);

  List<ReservedItemResponse> toResponses(List<ReservedItem> items);

  default ReservationResponse toReservation(List<ReservedItem> items) {
    return new ReservationResponse(toResponses(items));
  }
}
