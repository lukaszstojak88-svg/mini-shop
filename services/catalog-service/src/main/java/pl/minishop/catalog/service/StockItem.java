package pl.minishop.catalog.service;

/** A quantity of one product to reserve or release. */
public record StockItem(long productId, int quantity) {}
