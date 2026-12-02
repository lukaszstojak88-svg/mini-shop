package pl.minishop.catalog.api.response;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Stable pagination format of the API (backend-spec §2), independent of Spring's Page JSON. */
public record PageResponse<T>(
    List<T> content, int page, int size, long totalElements, int totalPages) {

  public static <S, T> PageResponse<T> from(Page<S> page, Function<S, T> contentMapper) {
    return new PageResponse<>(
        page.getContent().stream().map(contentMapper).toList(),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.getTotalPages());
  }
}
