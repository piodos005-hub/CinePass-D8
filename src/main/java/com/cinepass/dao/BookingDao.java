package com.cinepass.dao;

import com.cinepass.model.Booking;
import com.cinepass.model.BookingItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BookingDao {
    private static final String COLUMNS = "id, user_id, showtime_id, processed_by, seat_numbers, ticket_qty, ticket_total, concession_total, grand_total, payment_method, payment_status, booking_date";

    public int createBooking(Booking booking, List<BookingItem> items) {
        String insertBooking = "INSERT INTO bookings (user_id, showtime_id, processed_by, seat_numbers, ticket_qty, ticket_total, concession_total, grand_total, payment_status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String lastId = "SELECT last_insert_rowid()";
        String deductStock = "UPDATE concession_items SET stock_qty = stock_qty - ? WHERE id = ? AND status = 'ACTIVE' AND stock_qty >= ?";
        String insertItem = "INSERT INTO booking_items (booking_id, item_id, quantity, unit_price, subtotal) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Set<String> taken = takenSeats(conn, booking.showtimeId());
                for (String seat : booking.seatNumbers().split(",")) {
                    if (taken.contains(seat)) {
                        throw new SQLException("Seat " + seat + " is already taken");
                    }
                }
                int bookingId;
                try (PreparedStatement ps = conn.prepareStatement(insertBooking)) {
                    ps.setInt(1, booking.userId());
                    ps.setInt(2, booking.showtimeId());
                    ps.setInt(3, booking.processedBy());
                    ps.setString(4, booking.seatNumbers());
                    ps.setInt(5, booking.ticketQty());
                    ps.setDouble(6, booking.ticketTotal());
                    ps.setDouble(7, booking.concessionTotal());
                    ps.setDouble(8, booking.grandTotal());
                    ps.setString(9, booking.paymentStatus());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(lastId);
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    bookingId = rs.getInt(1);
                }
                for (BookingItem item : items) {
                    try (PreparedStatement ps = conn.prepareStatement(deductStock)) {
                        ps.setInt(1, item.quantity());
                        ps.setInt(2, item.itemId());
                        ps.setInt(3, item.quantity());
                        if (ps.executeUpdate() == 0) {
                            throw new SQLException("Not enough stock for " + item.itemName());
                        }
                    }
                    try (PreparedStatement ps = conn.prepareStatement(insertItem)) {
                        ps.setInt(1, bookingId);
                        ps.setInt(2, item.itemId());
                        ps.setInt(3, item.quantity());
                        ps.setDouble(4, item.unitPrice());
                        ps.setDouble(5, item.subtotal());
                        ps.executeUpdate();
                    }
                }
                conn.commit();
                return bookingId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return -1;
        }
    }

    public Set<String> getTakenSeats(int showtimeId) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return takenSeats(conn, showtimeId);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return new HashSet<>();
        }
    }

    public boolean recordPayment(int bookingId, int cashierId, String method) {
        String sql = "UPDATE bookings SET payment_status = 'PAID', payment_method = ?, processed_by = ?, paid_at = datetime('now', 'localtime') WHERE id = ? AND payment_status = 'PENDING'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, method.toUpperCase());
            ps.setInt(2, cashierId);
            ps.setInt(3, bookingId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public boolean cancelBooking(int bookingId) {
        String cancel = "UPDATE bookings SET payment_status = 'CANCELLED' WHERE id = ? AND payment_status = 'PENDING'";
        String selectItems = "SELECT item_id, quantity FROM booking_items WHERE booking_id = ?";
        String restoreStock = "UPDATE concession_items SET stock_qty = stock_qty + ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(cancel)) {
                    ps.setInt(1, bookingId);
                    if (ps.executeUpdate() == 0) {
                        conn.rollback();
                        return false;
                    }
                }
                List<int[]> returned = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(selectItems)) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            returned.add(new int[]{rs.getInt("item_id"), rs.getInt("quantity")});
                        }
                    }
                }
                for (int[] row : returned) {
                    try (PreparedStatement ps = conn.prepareStatement(restoreStock)) {
                        ps.setInt(1, row[1]);
                        ps.setInt(2, row[0]);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public Booking getBookingById(int bookingId) {
        String sql = "SELECT " + COLUMNS + " FROM bookings WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapBooking(rs);
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return null;
    }

    public List<Booking> getAllBookings() {
        String sql = "SELECT " + COLUMNS + " FROM bookings ORDER BY id DESC";
        List<Booking> bookings = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                bookings.add(mapBooking(rs));
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return bookings;
    }

    public List<Booking> getBookingsByUserId(int userId) {
        String sql = "SELECT " + COLUMNS + " FROM bookings WHERE user_id = ? ORDER BY id DESC";
        List<Booking> bookings = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bookings.add(mapBooking(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return bookings;
    }

    public List<BookingItem> getBookingItems(int bookingId) {
        String sql = "SELECT bi.id, bi.booking_id, bi.item_id, c.item_name, bi.quantity, bi.unit_price, bi.subtotal "
                + "FROM booking_items bi JOIN concession_items c ON bi.item_id = c.id WHERE bi.booking_id = ?";
        List<BookingItem> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new BookingItem(
                            rs.getInt("id"),
                            rs.getInt("booking_id"),
                            rs.getInt("item_id"),
                            rs.getString("item_name"),
                            rs.getInt("quantity"),
                            rs.getDouble("unit_price"),
                            rs.getDouble("subtotal")));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return items;
    }

    public double[] getTodaySummary(int cashierId) {
        String sql = "SELECT COUNT(*), COALESCE(SUM(ticket_total), 0), COALESCE(SUM(concession_total), 0), COALESCE(SUM(grand_total), 0) "
                + "FROM bookings WHERE processed_by = ? AND payment_status = 'PAID' AND date(paid_at) = date('now', 'localtime')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cashierId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new double[]{rs.getInt(1), rs.getDouble(2), rs.getDouble(3), rs.getDouble(4)};
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return new double[]{0, 0, 0, 0};
    }

    private Set<String> takenSeats(Connection conn, int showtimeId) throws SQLException {
        String sql = "SELECT seat_numbers FROM bookings WHERE showtime_id = ? AND payment_status <> 'CANCELLED'";
        Set<String> taken = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, showtimeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    for (String seat : rs.getString("seat_numbers").split(",")) {
                        taken.add(seat.trim());
                    }
                }
            }
        }
        return taken;
    }

    private Booking mapBooking(ResultSet rs) throws SQLException {
        return new Booking(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getInt("showtime_id"),
                rs.getInt("processed_by"),
                rs.getString("seat_numbers"),
                rs.getInt("ticket_qty"),
                rs.getDouble("ticket_total"),
                rs.getDouble("concession_total"),
                rs.getDouble("grand_total"),
                rs.getString("payment_method"),
                rs.getString("payment_status"),
                rs.getString("booking_date"));
    }
}
