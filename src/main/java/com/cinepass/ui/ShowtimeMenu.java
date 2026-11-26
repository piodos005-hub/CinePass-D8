package com.cinepass.ui;

import com.cinepass.dao.ActivityLogDao;
import com.cinepass.dao.MovieDao;
import com.cinepass.dao.ShowtimeDao;
import com.cinepass.model.Movie;
import com.cinepass.model.Showtime;
import com.cinepass.model.User;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class ShowtimeMenu {
    private static final int MAX_SEATS = 156;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final ShowtimeDao showtimeDao;
    private final MovieDao movieDao;
    private final ActivityLogDao logDao;
    private final Scanner scanner;
    private final User admin;

    public ShowtimeMenu(ShowtimeDao showtimeDao, MovieDao movieDao, ActivityLogDao logDao, Scanner scanner, User admin) {
        this.showtimeDao = showtimeDao;
        this.movieDao = movieDao;
        this.logDao = logDao;
        this.scanner = scanner;
        this.admin = admin;
    }

    public void start() {
        while (true) {
            System.out.println();
            System.out.println("=== Showtime Management ===");
            System.out.println("1. View All Showtimes");
            System.out.println("2. Add Showtime");
            System.out.println("3. Edit Showtime");
            System.out.println("4. Set Showtime Status");
            System.out.println("5. Back");
            int choice = readInt("Choose: ");
            switch (choice) {
                case 1 -> printShowtimes(showtimeDao.getAllShowtimes());
                case 2 -> addShowtime();
                case 3 -> editShowtime();
                case 4 -> setStatus();
                case 5 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void addShowtime() {
        List<Movie> movies = movieDao.getAllMovies();
        if (movies.isEmpty()) {
            System.out.println("No movies found.");
            return;
        }
        String line = "+" + "-".repeat(7) + "+" + "-".repeat(24) + "+";
        System.out.println(line);
        System.out.printf("| %-5s | %-22s |%n", "ID", "TITLE");
        System.out.println(line);
        for (Movie m : movies) {
            System.out.printf("| %-5s | %-22.22s |%n", m.id(), m.title());
        }
        System.out.println(line);
        int movieId = 0;
        while (movieId == 0) {
            System.out.println("0. Back");
            int id = readInt("Movie ID: ");
            if (id == 0) {
                return;
            }
            boolean found = movies.stream().anyMatch(m -> m.id() == id);
            if (found) {
                movieId = id;
            } else {
                System.out.println("Movie not found.");
            }
        }
        System.out.println("0. Back");
        LocalDate date = readDate("Date (YYYY-MM-DD): ");
        if (date == null) {
            return;
        }
        LocalTime time = readTime("Time (HH:MM): ");
        if (time == null) {
            return;
        }
        int screen = readPositiveInt("Screen No: ");
        if (screen == 0) {
            return;
        }
        double price = readPositiveDouble("Ticket Price: ");
        if (price == 0) {
            return;
        }
        int seats = -1;
        while (seats == -1) {
            int value = readPositiveInt("Total Seats: ");
            if (value == 0) {
                return;
            }
            if (value > MAX_SEATS) {
                System.out.println("Maximum is " + MAX_SEATS + ".");
            } else {
                seats = value;
            }
        }
        int id = showtimeDao.addShowtime(movieId, date.toString(), time.toString(), screen, price, seats);
        if (id > 0) {
            System.out.println("Showtime added. Showtime ID: " + id);
            logDao.logAction(admin.id(), "SHOWTIME_ADDED", "Admin " + admin.id() + " added Showtime #" + id + " for Movie #" + movieId);
        } else {
            System.out.println("Add failed.");
        }
    }

    private void editShowtime() {
        List<Showtime> showtimes = showtimeDao.getAllShowtimes();
        printShowtimes(showtimes);
        if (showtimes.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readInt("Showtime ID: ");
            if (id == 0) {
                return;
            }
            boolean found = showtimes.stream().anyMatch(s -> s.id() == id);
            if (!found) {
                System.out.println("Showtime not found.");
                continue;
            }
            System.out.println("0. Back");
            LocalDate date = readDate("Date (YYYY-MM-DD): ");
            if (date == null) {
                return;
            }
            LocalTime time = readTime("Time (HH:MM): ");
            if (time == null) {
                return;
            }
            int screen = readPositiveInt("Screen No: ");
            if (screen == 0) {
                return;
            }
            double price = readPositiveDouble("Ticket Price: ");
            if (price == 0) {
                return;
            }
            if (showtimeDao.updateShowtime(id, date.toString(), time.toString(), screen, price)) {
                System.out.println("Showtime updated.");
                logDao.logAction(admin.id(), "SHOWTIME_UPDATED", "Admin " + admin.id() + " updated Showtime #" + id);
            } else {
                System.out.println("Update failed.");
            }
            return;
        }
    }

    private void setStatus() {
        List<Showtime> showtimes = showtimeDao.getAllShowtimes();
        printShowtimes(showtimes);
        if (showtimes.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readInt("Showtime ID: ");
            if (id == 0) {
                return;
            }
            boolean found = showtimes.stream().anyMatch(s -> s.id() == id);
            if (!found) {
                System.out.println("Showtime not found.");
                continue;
            }
            System.out.println("0. Back");
            String status = readStatus();
            if (status == null) {
                return;
            }
            if (showtimeDao.updateShowtimeStatus(id, status)) {
                System.out.println("Showtime status updated.");
                logDao.logAction(admin.id(), "SHOWTIME_STATUS_UPDATED", "Admin " + admin.id() + " set Showtime #" + id + " to " + status);
            } else {
                System.out.println("Update failed.");
            }
            return;
        }
    }

    private void printShowtimes(List<Showtime> showtimes) {
        if (showtimes.isEmpty()) {
            System.out.println("No showtimes found.");
            return;
        }
        String line = "+" + "-".repeat(7) + "+" + "-".repeat(22) + "+" + "-".repeat(12) + "+" + "-".repeat(7) + "+" + "-".repeat(8)
                + "+" + "-".repeat(10) + "+" + "-".repeat(7) + "+" + "-".repeat(12) + "+";
        String format = "| %-5s | %-20.20s | %-10s | %-5s | %-6s | %-8s | %-5s | %-10s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "MOVIE", "DATE", "TIME", "SCREEN", "PRICE", "SEATS", "STATUS");
        System.out.println(line);
        for (Showtime s : showtimes) {
            System.out.printf(format, s.id(), s.movieTitle(), s.showDate(), s.startTime(), s.screenNo(),
                    String.format("%.2f", s.ticketPrice()), s.totalSeats(), s.status());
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

    private double readPositiveDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double value = Double.parseDouble(scanner.nextLine().trim());
                if (value >= 0) {
                    return value;
                }
            } catch (NumberFormatException e) {
            }
            System.out.println("Invalid input.");
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.equals("0")) {
                return null;
            }
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date.");
            }
        }
    }

    private LocalTime readTime(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.equals("0")) {
                return null;
            }
            try {
                return LocalTime.parse(input, TIME_FORMAT);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid time.");
            }
        }
    }

    private String readStatus() {
        while (true) {
            System.out.print("Status (ACTIVE/INACTIVE): ");
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("0")) {
                return null;
            }
            if (input.equals("ACTIVE") || input.equals("INACTIVE")) {
                return input;
            }
            System.out.println("Invalid status.");
        }
    }
}
