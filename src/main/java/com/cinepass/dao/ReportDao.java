package com.cinepass.dao;

import com.cinepass.model.OccupancyRow;
import com.cinepass.model.ReportRow;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReportDao {

    public List<ReportRow> getTicketSalesByMovie(String fromDate, String toDate) {
        String sql = "SELECT m.title, COALESCE(SUM(b.ticket_qty), 0), COALESCE(SUM(b.ticket_total), 0) "
                + "FROM bookings b JOIN showtimes s ON b.showtime_id = s.id JOIN movies m ON s.movie_id = m.id "
                + "WHERE b.payment_status = 'PAID' AND date(b.paid_at) BETWEEN ? AND ? "
                + "GROUP BY m.id, m.title ORDER BY SUM(b.ticket_total) DESC";
        return queryRows(sql, fromDate, toDate);
    }

    public List<ReportRow> getConcessionSalesByItem(String fromDate, String toDate) {
        String sql = "SELECT c.item_name, COALESCE(SUM(bi.quantity), 0), COALESCE(SUM(bi.subtotal), 0) "
                + "FROM booking_items bi JOIN bookings b ON bi.booking_id = b.id JOIN concession_items c ON bi.item_id = c.id "
                + "WHERE b.payment_status = 'PAID' AND date(b.paid_at) BETWEEN ? AND ? "
                + "GROUP BY c.id, c.item_name ORDER BY SUM(bi.quantity) DESC";
        return queryRows(sql, fromDate, toDate);
    }

    public List<ReportRow> getBookingCountByStatus(String fromDate, String toDate) {
        String sql = "SELECT payment_status, COUNT(*), 0 FROM bookings "
                + "WHERE date(booking_date) BETWEEN ? AND ? GROUP BY payment_status ORDER BY payment_status";
        return queryRows(sql, fromDate, toDate);
    }

    public double[] getGrossSales(String fromDate, String toDate) {
        String sql = "SELECT COALESCE(SUM(ticket_total), 0), COALESCE(SUM(concession_total), 0), COALESCE(SUM(grand_total), 0) "
                + "FROM bookings WHERE payment_status = 'PAID' AND date(paid_at) BETWEEN ? AND ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDate);
            ps.setString(2, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new double[]{rs.getDouble(1), rs.getDouble(2), rs.getDouble(3)};
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return new double[]{0, 0, 0};
    }

    public List<OccupancyRow> getOccupancy() {
        String sql = "SELECT s.id, m.title, s.show_date, s.start_time, "
                + "COALESCE(SUM(CASE WHEN b.payment_status <> 'CANCELLED' THEN b.ticket_qty ELSE 0 END), 0), s.total_seats "
                + "FROM showtimes s JOIN movies m ON s.movie_id = m.id LEFT JOIN bookings b ON b.showtime_id = s.id "
                + "GROUP BY s.id, m.title, s.show_date, s.start_time, s.total_seats ORDER BY s.show_date, s.start_time";
        List<OccupancyRow> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new OccupancyRow(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getInt(6)));
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return rows;
    }

    private List<ReportRow> queryRows(String sql, String fromDate, String toDate) {
        List<ReportRow> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fromDate);
            ps.setString(2, toDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ReportRow(rs.getString(1), rs.getInt(2), rs.getDouble(3)));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return rows;
    }
}
