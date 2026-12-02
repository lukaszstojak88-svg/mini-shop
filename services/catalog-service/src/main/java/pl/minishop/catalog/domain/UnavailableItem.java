package pl.minishop.catalog.domain;

/**
 * A reservation line that cannot be fulfilled; {@code available} is the stock seen in the
 * transaction.
 */
public record UnavailableItem(long productId, int requested, int available) {}
