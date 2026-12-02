package pl.minishop.catalog.api;

import java.util.List;

public record ReservationResponse(List<ReservedItemResponse> items) {}
