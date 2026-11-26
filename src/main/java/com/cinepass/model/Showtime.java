package com.cinepass.model;

public record Showtime(int id, int movieId, String movieTitle, String showDate, String startTime, int screenNo, double ticketPrice, int totalSeats, String status) {
}
