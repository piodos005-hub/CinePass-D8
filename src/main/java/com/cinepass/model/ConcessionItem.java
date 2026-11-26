package com.cinepass.model;

public record ConcessionItem(int id, String itemName, String category, double price, int stockQty, int reorderLevel, String status) {
}
