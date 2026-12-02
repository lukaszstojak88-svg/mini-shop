package pl.minishop.catalog.api;

/** A query parameter has an invalid value; reported as 400 VALIDATION_ERROR for that parameter. */
public class InvalidRequestParameterException extends RuntimeException {

  private final String parameter;

  public InvalidRequestParameterException(String parameter, String message) {
    super(message);
    this.parameter = parameter;
  }

  String getParameter() {
    return parameter;
  }
}
