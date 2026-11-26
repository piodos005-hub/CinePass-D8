package com.cinepass.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseInitializer {

    public static void initialize() {
        String usersTable = "CREATE TABLE IF NOT EXISTS users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "username TEXT NOT NULL UNIQUE, "
                + "password TEXT NOT NULL, "
                + "roles TEXT NOT NULL, "
                + "status TEXT NOT NULL DEFAULT 'PENDING')";
        String logsTable = "CREATE TABLE IF NOT EXISTS activity_logs ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "action_type TEXT NOT NULL, "
                + "description TEXT NOT NULL, "
                + "timestamp TEXT NOT NULL DEFAULT (datetime('now', 'localtime')), "
                + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)";
        String moviesTable = "CREATE TABLE IF NOT EXISTS movies ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "genre TEXT NOT NULL, "
                + "duration_minutes INTEGER NOT NULL, "
                + "rating TEXT NOT NULL, "
                + "status TEXT NOT NULL DEFAULT 'NOW_SHOWING')";
        String showtimesTable = "CREATE TABLE IF NOT EXISTS showtimes ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "movie_id INTEGER NOT NULL, "
                + "show_date TEXT NOT NULL, "
                + "start_time TEXT NOT NULL, "
                + "screen_no INTEGER NOT NULL, "
                + "ticket_price REAL NOT NULL, "
                + "total_seats INTEGER NOT NULL, "
                + "status TEXT NOT NULL DEFAULT 'ACTIVE', "
                + "FOREIGN KEY (movie_id) REFERENCES movies(id))";
        String concessionTable = "CREATE TABLE IF NOT EXISTS concession_items ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "item_name TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "price REAL NOT NULL, "
                + "stock_qty INTEGER NOT NULL, "
                + "reorder_level INTEGER NOT NULL, "
                + "status TEXT NOT NULL DEFAULT 'ACTIVE')";
        String bookingsTable = "CREATE TABLE IF NOT EXISTS bookings ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "showtime_id INTEGER NOT NULL, "
                + "processed_by INTEGER NOT NULL, "
                + "seat_numbers TEXT NOT NULL, "
                + "ticket_qty INTEGER NOT NULL, "
                + "ticket_total REAL NOT NULL, "
                + "concession_total REAL NOT NULL DEFAULT 0, "
                + "grand_total REAL NOT NULL, "
                + "payment_method TEXT, "
                + "payment_status TEXT NOT NULL DEFAULT 'PENDING', "
                + "booking_date TEXT NOT NULL DEFAULT (datetime('now', 'localtime')), "
                + "paid_at TEXT, "
                + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (showtime_id) REFERENCES showtimes(id), "
                + "FOREIGN KEY (processed_by) REFERENCES users(id))";
        String bookingItemsTable = "CREATE TABLE IF NOT EXISTS booking_items ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "booking_id INTEGER NOT NULL, "
                + "item_id INTEGER NOT NULL, "
                + "quantity INTEGER NOT NULL, "
                + "unit_price REAL NOT NULL, "
                + "subtotal REAL NOT NULL, "
                + "FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (item_id) REFERENCES concession_items(id))";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            st.execute(usersTable);
            st.execute(logsTable);
            st.execute(moviesTable);
            st.execute(showtimesTable);
            st.execute(concessionTable);
            st.execute(bookingsTable);
            st.execute(bookingItemsTable);
            seedAdmin(conn);
            seedMovies(conn);
            seedShowtimes(conn);
            seedConcessionItems(conn);
            System.out.println("Database initialized.");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private static boolean isEmpty(Connection conn, String countSql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(countSql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static void seedAdmin(Connection conn) throws SQLException {
        String sql = "INSERT OR IGNORE INTO users (username, password, roles, status) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "admin");
            ps.setString(2, "admin123");
            ps.setString(3, "ADMIN");
            ps.setString(4, "APPROVED");
            ps.executeUpdate();
        }
    }

    private static void seedMovies(Connection conn) throws SQLException {
        if (!isEmpty(conn, "SELECT COUNT(*) FROM movies")) {
            return;
        }
        Object[][] data = {
                {"Shadow Run", "Action", 120, "PG-13", "NOW_SHOWING"},
                {"Love in Cebu", "Romance", 105, "PG", "NOW_SHOWING"},
                {"The Haunting Hour", "Horror", 98, "R-16", "NOW_SHOWING"},
                {"Space Pups", "Animation", 90, "G", "NOW_SHOWING"}
        };
        String sql = "INSERT INTO movies (title, genre, duration_minutes, rating, status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] row : data) {
                for (int i = 0; i < row.length; i++) {
                    ps.setObject(i + 1, row[i]);
                }
                ps.executeUpdate();
            }
        }
    }

    private static void seedShowtimes(Connection conn) throws SQLException {
        if (!isEmpty(conn, "SELECT COUNT(*) FROM showtimes")) {
            return;
        }
        Object[][] data = {
                {1, "+0 day", "14:00", 1, 250.0, 30, "ACTIVE"},
                {1, "+1 day", "18:30", 2, 300.0, 30, "ACTIVE"},
                {2, "+0 day", "16:00", 1, 250.0, 30, "ACTIVE"},
                {2, "+2 day", "20:00", 3, 300.0, 30, "ACTIVE"},
                {3, "+1 day", "21:00", 2, 280.0, 30, "ACTIVE"},
                {4, "+0 day", "10:00", 3, 200.0, 30, "ACTIVE"},
                {4, "+1 day", "13:00", 1, 200.0, 30, "ACTIVE"}
        };
        String sql = "INSERT INTO showtimes (movie_id, show_date, start_time, screen_no, ticket_price, total_seats, status) VALUES (?, date('now', 'localtime', ?), ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] row : data) {
                for (int i = 0; i < row.length; i++) {
                    ps.setObject(i + 1, row[i]);
                }
                ps.executeUpdate();
            }
        }
    }

    private static void seedConcessionItems(Connection conn) throws SQLException {
        if (!isEmpty(conn, "SELECT COUNT(*) FROM concession_items")) {
            return;
        }
        Object[][] data = {
                {"Popcorn", "SNACK", 120.0, 50, 10, "ACTIVE"},
                {"Nachos", "SNACK", 100.0, 40, 10, "ACTIVE"},
                {"Hotdog", "SNACK", 90.0, 30, 10, "ACTIVE"},
                {"Soda", "DRINK", 60.0, 80, 15, "ACTIVE"},
                {"Iced Tea", "DRINK", 55.0, 60, 15, "ACTIVE"},
                {"Bottled Water", "DRINK", 35.0, 100, 20, "ACTIVE"}
        };
        String sql = "INSERT INTO concession_items (item_name, category, price, stock_qty, reorder_level, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] row : data) {
                for (int i = 0; i < row.length; i++) {
                    ps.setObject(i + 1, row[i]);
                }
                ps.executeUpdate();
            }
        }
    }
}
