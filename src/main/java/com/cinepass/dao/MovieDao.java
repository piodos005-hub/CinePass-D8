package com.cinepass.dao;

import com.cinepass.model.Movie;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MovieDao {
    private static final String COLUMNS = "id, title, genre, duration_minutes, rating, status";

    public List<Movie> getNowShowingMovies() {
        String sql = "SELECT " + COLUMNS + " FROM movies WHERE status = ? ORDER BY title";
        List<Movie> movies = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "NOW_SHOWING");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    movies.add(mapMovie(rs));
                }
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return movies;
    }

    public List<Movie> getAllMovies() {
        String sql = "SELECT " + COLUMNS + " FROM movies ORDER BY id";
        List<Movie> movies = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                movies.add(mapMovie(rs));
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return movies;
    }

    public int addMovie(Movie movie) {
        String sql = "INSERT INTO movies (title, genre, duration_minutes, rating, status) VALUES (?, ?, ?, ?, ?)";
        String lastId = "SELECT last_insert_rowid()";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, movie.title());
            ps.setString(2, movie.genre());
            ps.setInt(3, movie.durationMinutes());
            ps.setString(4, movie.rating());
            ps.setString(5, movie.status());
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

    public boolean updateMovie(int id, String title, String genre, int durationMinutes, String rating) {
        String sql = "UPDATE movies SET title = ?, genre = ?, duration_minutes = ?, rating = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, genre);
            ps.setInt(3, durationMinutes);
            ps.setString(4, rating);
            ps.setInt(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public boolean updateMovieStatus(int id, String status) {
        String sql = "UPDATE movies SET status = ? WHERE id = ?";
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

    private Movie mapMovie(ResultSet rs) throws SQLException {
        return new Movie(
                rs.getInt("id"),
                rs.getString("title"),
                rs.getString("genre"),
                rs.getInt("duration_minutes"),
                rs.getString("rating"),
                rs.getString("status"));
    }
}
