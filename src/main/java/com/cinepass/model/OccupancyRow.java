package com.cinepass.model;

public record OccupancyRow(int showtimeId, String movieTitle, String showDate, String startTime, int sold, int totalSeats) {
}
