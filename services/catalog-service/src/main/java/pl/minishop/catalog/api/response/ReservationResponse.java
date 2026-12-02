package pl.minishop.catalog.api.response;

import java.util.List;

public record ReservationResponse(List<ReservedItemResponse> items) {}
