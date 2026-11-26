package com.cinepass.model;

public record BookingItem(int id, int bookingId, int itemId, String itemName, int quantity, double unitPrice, double subtotal) {
}
