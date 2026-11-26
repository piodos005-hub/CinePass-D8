package com.cinepass.dao;

import com.cinepass.model.ConcessionItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ConcessionDao {
    private static final String COLUMNS = "id, item_name, category, price, stock_qty, reorder_level, status";

    public List<ConcessionItem> getActiveItems() {
        String sql = "SELECT " + COLUMNS + " FROM concession_items WHERE status = ? ORDER BY category, item_name";
        List<ConcessionItem> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "ACTIVE");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItem(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return items;
    }

    public List<ConcessionItem> getAllItems() {
        String sql = "SELECT " + COLUMNS + " FROM concession_items ORDER BY id";
        List<ConcessionItem> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(mapItem(rs));
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return items;
    }

    public List<ConcessionItem> getLowStockItems() {
        String sql = "SELECT " + COLUMNS + " FROM concession_items WHERE status = ? AND stock_qty <= reorder_level ORDER BY stock_qty";
        List<ConcessionItem> items = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "ACTIVE");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItem(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return items;
    }

    public int addItem(String itemName, String category, double price, int stockQty, int reorderLevel) {
        String sql = "INSERT INTO concession_items (item_name, category, price, stock_qty, reorder_level, status) VALUES (?, ?, ?, ?, ?, 'ACTIVE')";
        String lastId = "SELECT last_insert_rowid()";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemName);
            ps.setString(2, category);
            ps.setDouble(3, price);
            ps.setInt(4, stockQty);
            ps.setInt(5, reorderLevel);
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

    public boolean updatePrice(int id, double price) {
        String sql = "UPDATE concession_items SET price = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, price);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public boolean restock(int id, int quantity) {
        String sql = "UPDATE concession_items SET stock_qty = stock_qty + ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public boolean updateItemStatus(int id, String status) {
        String sql = "UPDATE concession_items SET status = ? WHERE id = ?";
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

    private ConcessionItem mapItem(ResultSet rs) throws SQLException {
        return new ConcessionItem(
                rs.getInt("id"),
                rs.getString("item_name"),
                rs.getString("category"),
                rs.getDouble("price"),
                rs.getInt("stock_qty"),
                rs.getInt("reorder_level"),
                rs.getString("status"));
    }
}
