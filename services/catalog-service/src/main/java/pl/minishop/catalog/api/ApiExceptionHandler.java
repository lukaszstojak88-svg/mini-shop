package pl.minishop.catalog.api;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pl.minishop.catalog.api.response.UnavailableItemResponse;
import pl.minishop.catalog.domain.DuplicateProductException;
import pl.minishop.catalog.domain.InsufficientStockException;
import pl.minishop.catalog.domain.InvalidProductDataException;
import pl.minishop.catalog.domain.ProductNotFoundException;
import pl.minishop.catalog.domain.ProductVersionConflictException;

/**
 * Maps every error to Problem Details (RFC 9457) with a stable {@code code} property. Framework
 * errors are handled by {@link ResponseEntityExceptionHandler}; their {@code code} is added in
 * {@link #createResponseEntity}.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  static final String CODE_PROPERTY = "code";
  static final String ERRORS_PROPERTY = "errors";
  static final String UNAVAILABLE_PROPERTY = "unavailable";
  static final String ITEMS_FIELD = "items";

  record FieldViolation(String field, String message) {}

  @ExceptionHandler(ProductNotFoundException.class)
  ProblemDetail handleProductNotFound(ProductNotFoundException ex, HttpServletRequest request) {
    return problem(HttpStatus.NOT_FOUND, ErrorCode.PRODUCT_NOT_FOUND, ex.getMessage(), request);
  }

  @ExceptionHandler({
    ProductVersionConflictException.class,
    ObjectOptimisticLockingFailureException.class
  })
  ProblemDetail handleVersionConflict(RuntimeException ex, HttpServletRequest request) {
    // A concurrent update detected at flush time is the same conflict for the client.
    return problem(
        HttpStatus.CONFLICT,
        ErrorCode.PRODUCT_VERSION_CONFLICT,
        "The product was modified by someone else; reload it and try again",
        request);
  }

  @ExceptionHandler(InvalidRequestParameterException.class)
  ProblemDetail handleInvalidParameter(
      InvalidRequestParameterException ex, HttpServletRequest request) {
    return validationProblem(
        List.of(new FieldViolation(ex.getParameter(), ex.getMessage())), request);
  }

  @ExceptionHandler(InsufficientStockException.class)
  ProblemDetail handleInsufficientStock(InsufficientStockException ex, HttpServletRequest request) {
    ProblemDetail problemDetail =
        problem(HttpStatus.CONFLICT, ErrorCode.INSUFFICIENT_STOCK, ex.getMessage(), request);
    problemDetail.setProperty(
        UNAVAILABLE_PROPERTY,
        ex.getUnavailable().stream().map(UnavailableItemResponse::from).toList());
    return problemDetail;
  }

  @ExceptionHandler(DuplicateProductException.class)
  ProblemDetail handleDuplicateProduct(DuplicateProductException ex, HttpServletRequest request) {
    return validationProblem(
        List.of(new FieldViolation(ITEMS_FIELD, "must not contain duplicate productId")), request);
  }

  @ExceptionHandler(InvalidProductDataException.class)
  ProblemDetail handleInvalidProductData(
      InvalidProductDataException ex, HttpServletRequest request) {
    return problem(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, ex.getMessage(), request);
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
    log.error(
        "Unexpected error while handling {} {}", request.getMethod(), request.getRequestURI(), ex);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR,
        ErrorCode.INTERNAL_ERROR,
        "Unexpected error; the request could not be processed",
        request);
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<FieldViolation> violations =
        ex.getBindingResult().getFieldErrors().stream()
            .map(ApiExceptionHandler::toViolation)
            .toList();
    return ResponseEntity.badRequest().body(validationProblem(violations, servletRequest(request)));
  }

  @Override
  protected ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    List<FieldViolation> violations =
        List.of(new FieldViolation(ex.getPropertyName(), "has an invalid format"));
    return ResponseEntity.badRequest().body(validationProblem(violations, servletRequest(request)));
  }

  /** Adds {@code code} and {@code instance} to Problem Details built by the framework. */
  @Override
  protected ResponseEntity<Object> createResponseEntity(
      Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    if (body instanceof ProblemDetail problemDetail) {
      problemDetail.setProperty(CODE_PROPERTY, frameworkErrorCode(status));
      problemDetail.setInstance(URI.create(servletRequest(request).getRequestURI()));
    }
    return super.createResponseEntity(body, headers, status, request);
  }

  private static String frameworkErrorCode(HttpStatusCode status) {
    if (status.value() == HttpStatus.BAD_REQUEST.value()) {
      return ErrorCode.VALIDATION_ERROR.name();
    }
    HttpStatus resolved = HttpStatus.resolve(status.value());
    return resolved != null ? resolved.name() : ErrorCode.INTERNAL_ERROR.name();
  }

  private static FieldViolation toViolation(FieldError error) {
    return new FieldViolation(error.getField(), error.getDefaultMessage());
  }

  private static ProblemDetail validationProblem(
      List<FieldViolation> violations, HttpServletRequest request) {
    ProblemDetail problemDetail =
        problem(
            HttpStatus.BAD_REQUEST,
            ErrorCode.VALIDATION_ERROR,
            "The request contains invalid data",
            request);
    problemDetail.setProperties(
        Map.of(CODE_PROPERTY, ErrorCode.VALIDATION_ERROR.name(), ERRORS_PROPERTY, violations));
    return problemDetail;
  }

  private static ProblemDetail problem(
      HttpStatus status, ErrorCode code, String detail, HttpServletRequest request) {
    ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
    problemDetail.setProperty(CODE_PROPERTY, code.name());
    problemDetail.setInstance(URI.create(request.getRequestURI()));
    return problemDetail;
  }

  private static HttpServletRequest servletRequest(WebRequest request) {
    return ((ServletWebRequest) request).getRequest();
  }
}
