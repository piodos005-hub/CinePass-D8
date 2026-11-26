package com.cinepass.model;

public record Booking(int id, int userId, int showtimeId, int processedBy, String seatNumbers, int ticketQty, double ticketTotal, double concessionTotal, double grandTotal, String paymentMethod, String paymentStatus, String bookingDate) {
}
