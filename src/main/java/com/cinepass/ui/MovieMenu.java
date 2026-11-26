package com.cinepass.ui;

import com.cinepass.dao.ActivityLogDao;
import com.cinepass.dao.MovieDao;
import com.cinepass.model.Movie;
import com.cinepass.model.User;

import java.util.List;
import java.util.Scanner;

public class MovieMenu {
    private final MovieDao movieDao;
    private final ActivityLogDao logDao;
    private final Scanner scanner;
    private final User admin;

    public MovieMenu(MovieDao movieDao, ActivityLogDao logDao, Scanner scanner, User admin) {
        this.movieDao = movieDao;
        this.logDao = logDao;
        this.scanner = scanner;
        this.admin = admin;
    }

    public void start() {
        while (true) {
            System.out.println();
            System.out.println("=== Movie Management ===");
            System.out.println("1. View All Movies");
            System.out.println("2. Add Movie");
            System.out.println("3. Edit Movie");
            System.out.println("4. Set Movie Status");
            System.out.println("5. Back");
            int choice = readInt("Choose: ");
            switch (choice) {
                case 1 -> printMovies(movieDao.getAllMovies());
                case 2 -> addMovie();
                case 3 -> editMovie();
                case 4 -> setStatus();
                case 5 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void addMovie() {
        System.out.println("0. Back");
        String title = readText("Title: ");
        if (title == null) {
            return;
        }
        String genre = readText("Genre: ");
        if (genre == null) {
            return;
        }
        int duration = readPositiveInt("Duration Minutes: ");
        if (duration == 0) {
            return;
        }
        String rating = readText("Rating: ");
        if (rating == null) {
            return;
        }
        int id = movieDao.addMovie(new Movie(0, title, genre, duration, rating, "NOW_SHOWING"));
        if (id > 0) {
            System.out.println("Movie added. Movie ID: " + id);
            logDao.logAction(admin.id(), "MOVIE_ADDED", "Admin " + admin.id() + " added Movie #" + id + " (" + title + ")");
        } else {
            System.out.println("Add failed.");
        }
    }

    private void editMovie() {
        List<Movie> movies = movieDao.getAllMovies();
        printMovies(movies);
        if (movies.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readInt("Movie ID: ");
            if (id == 0) {
                return;
            }
            boolean found = movies.stream().anyMatch(m -> m.id() == id);
            if (!found) {
                System.out.println("Movie not found.");
                continue;
            }
            System.out.println("0. Back");
            String title = readText("Title: ");
            if (title == null) {
                return;
            }
            String genre = readText("Genre: ");
            if (genre == null) {
                return;
            }
            int duration = readPositiveInt("Duration Minutes: ");
            if (duration == 0) {
                return;
            }
            String rating = readText("Rating: ");
            if (rating == null) {
                return;
            }
            if (movieDao.updateMovie(id, title, genre, duration, rating)) {
                System.out.println("Movie updated.");
                logDao.logAction(admin.id(), "MOVIE_UPDATED", "Admin " + admin.id() + " updated Movie #" + id);
            } else {
                System.out.println("Update failed.");
            }
            return;
        }
    }

    private void setStatus() {
        List<Movie> movies = movieDao.getAllMovies();
        printMovies(movies);
        if (movies.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readInt("Movie ID: ");
            if (id == 0) {
                return;
            }
            boolean found = movies.stream().anyMatch(m -> m.id() == id);
            if (!found) {
                System.out.println("Movie not found.");
                continue;
            }
            System.out.println("0. Back");
            String status = readStatus();
            if (status == null) {
                return;
            }
            if (movieDao.updateMovieStatus(id, status)) {
                System.out.println("Movie status updated.");
                logDao.logAction(admin.id(), "MOVIE_STATUS_UPDATED", "Admin " + admin.id() + " set Movie #" + id + " to " + status);
            } else {
                System.out.println("Update failed.");
            }
            return;
        }
    }

    private void printMovies(List<Movie> movies) {
        if (movies.isEmpty()) {
            System.out.println("No movies found.");
            return;
        }
        String line = "+" + "-".repeat(7) + "+" + "-".repeat(24) + "+" + "-".repeat(14) + "+" + "-".repeat(10) + "+" + "-".repeat(10) + "+" + "-".repeat(14) + "+";
        String format = "| %-5s | %-22.22s | %-12.12s | %-8s | %-8s | %-12s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "TITLE", "GENRE", "RATING", "MINUTES", "STATUS");
        System.out.println(line);
        for (Movie m : movies) {
            System.out.printf(format, m.id(), m.title(), m.genre(), m.rating(), m.durationMinutes(), m.status());
        }
        System.out.println(line);
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input.");
            }
        }
    }

    private int readPositiveInt(String prompt) {
        while (true) {
            int value = readInt(prompt);
            if (value >= 0) {
                return value;
            }
            System.out.println("Invalid input.");
        }
    }

    private String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.equals("0")) {
                return null;
            }
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Invalid input.");
        }
    }

    private String readStatus() {
        while (true) {
            System.out.print("Status (NOW_SHOWING/ENDED): ");
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("0")) {
                return null;
            }
            if (input.equals("NOW_SHOWING") || input.equals("ENDED")) {
                return input;
            }
            System.out.println("Invalid status.");
        }
    }
}
