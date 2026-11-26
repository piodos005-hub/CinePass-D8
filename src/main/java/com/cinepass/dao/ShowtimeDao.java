package com.cinepass.dao;

import com.cinepass.model.Showtime;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ShowtimeDao {
    private static final String SELECT = "SELECT s.id, s.movie_id, m.title, s.show_date, s.start_time, s.screen_no, s.ticket_price, s.total_seats, s.status "
            + "FROM showtimes s JOIN movies m ON s.movie_id = m.id ";

    public List<Showtime> getActiveShowtimes() {
        String sql = SELECT + "WHERE s.status = ? AND m.status = ? ORDER BY s.show_date, s.start_time";
        List<Showtime> showtimes = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "ACTIVE");
            ps.setString(2, "NOW_SHOWING");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    showtimes.add(mapShowtime(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return showtimes;
    }

    public List<Showtime> getAllShowtimes() {
        String sql = SELECT + "ORDER BY s.show_date, s.start_time";
        List<Showtime> showtimes = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                showtimes.add(mapShowtime(rs));
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return showtimes;
    }

    public List<Showtime> getShowtimesByMovie(int movieId) {
        String sql = SELECT + "WHERE s.status = ? AND s.movie_id = ? ORDER BY s.show_date, s.start_time";
        List<Showtime> showtimes = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "ACTIVE");
            ps.setInt(2, movieId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    showtimes.add(mapShowtime(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return showtimes;
    }

    public Showtime getShowtimeById(int showtimeId) {
        String sql = SELECT + "WHERE s.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, showtimeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapShowtime(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return null;
    }

    public int addShowtime(int movieId, String showDate, String startTime, int screenNo, double ticketPrice, int totalSeats) {
        String sql = "INSERT INTO showtimes (movie_id, show_date, start_time, screen_no, ticket_price, total_seats, status) VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')";
        String lastId = "SELECT last_insert_rowid()";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, movieId);
            ps.setString(2, showDate);
            ps.setString(3, startTime);
            ps.setInt(4, screenNo);
            ps.setDouble(5, ticketPrice);
            ps.setInt(6, totalSeats);
            ps.executeUpdate();
            try (PreparedStatement idPs = conn.prepareStatement(lastId);
                 ResultSet rs = idPs.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return -1;
    }

    public boolean updateShowtime(int id, String showDate, String startTime, int screenNo, double ticketPrice) {
        String sql = "UPDATE showtimes SET show_date = ?, start_time = ?, screen_no = ?, ticket_price = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, showDate);
            ps.setString(2, startTime);
            ps.setInt(3, screenNo);
            ps.setDouble(4, ticketPrice);
            ps.setInt(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public boolean updateShowtimeStatus(int id, String status) {
        String sql = "UPDATE showtimes SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    private Showtime mapShowtime(ResultSet rs) throws SQLException {
        return new Showtime(
                rs.getInt("id"),
                rs.getInt("movie_id"),
                rs.getString("title"),
                rs.getString("show_date"),
                rs.getString("start_time"),
                rs.getInt("screen_no"),
                rs.getDouble("ticket_price"),
                rs.getInt("total_seats"),
                rs.getString("status"));
    }
}
