package pl.minishop.catalog.api.request;

import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import pl.minishop.catalog.api.InvalidRequestParameterException;

/** Validates the pagination and sorting parameters of the product list (backend-spec §2, §3.2). */
public final class ProductPageRequests {

  public static final String DEFAULT_PAGE = "0";
  public static final String DEFAULT_SIZE = "12";
  static final int MAX_SIZE = 50;

  private static final List<String> SORTABLE_PROPERTIES = List.of("name", "price", "createdAt");
  private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, "name");
  private static final String SORT_SEPARATOR = ",";

  private ProductPageRequests() {}

  public static Pageable of(int page, int size, String sort) {
    if (page < 0) {
      throw new InvalidRequestParameterException("page", "must be greater than or equal to 0");
    }
    if (size < 1 || size > MAX_SIZE) {
      throw new InvalidRequestParameterException("size", "must be between 1 and " + MAX_SIZE);
    }
    return PageRequest.of(page, size, parseSort(sort));
  }

  private static Sort parseSort(String sort) {
    if (sort == null || sort.isBlank()) {
      return DEFAULT_SORT;
    }
    String[] parts = sort.split(SORT_SEPARATOR, -1);
    if (parts.length > 2 || !SORTABLE_PROPERTIES.contains(parts[0].trim())) {
      throw new InvalidRequestParameterException(
          "sort",
          "must be one of " + SORTABLE_PROPERTIES + " optionally followed by ,asc or ,desc");
    }
    return Sort.by(parseDirection(parts), parts[0].trim());
  }

  private static Sort.Direction parseDirection(String[] parts) {
    if (parts.length == 1) {
      return Sort.Direction.ASC;
    }
    return switch (parts[1].trim().toLowerCase(Locale.ROOT)) {
      case "asc" -> Sort.Direction.ASC;
      case "desc" -> Sort.Direction.DESC;
      default ->
          throw new InvalidRequestParameterException("sort", "direction must be asc or desc");
    };
  }
}
