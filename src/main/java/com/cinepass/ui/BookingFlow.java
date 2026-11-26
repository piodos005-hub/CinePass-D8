package com.cinepass.ui;

import com.cinepass.dao.ActivityLogDao;
import com.cinepass.dao.BookingDao;
import com.cinepass.dao.ConcessionDao;
import com.cinepass.dao.MovieDao;
import com.cinepass.dao.ShowtimeDao;
import com.cinepass.model.Booking;
import com.cinepass.model.BookingItem;
import com.cinepass.model.ConcessionItem;
import com.cinepass.model.Movie;
import com.cinepass.model.Showtime;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

public class BookingFlow {
    private static final int SEATS_PER_ROW = 6;

    private final MovieDao movieDao;
    private final ShowtimeDao showtimeDao;
    private final ConcessionDao concessionDao;
    private final BookingDao bookingDao;
    private final ActivityLogDao logDao;
    private final Scanner scanner;

    public BookingFlow(MovieDao movieDao, ShowtimeDao showtimeDao, ConcessionDao concessionDao,
                       BookingDao bookingDao, ActivityLogDao logDao, Scanner scanner) {
        this.movieDao = movieDao;
        this.showtimeDao = showtimeDao;
        this.concessionDao = concessionDao;
        this.bookingDao = bookingDao;
        this.logDao = logDao;
        this.scanner = scanner;
    }

    public void browseMovies() {
        List<Movie> movies = movieDao.getNowShowingMovies();
        if (movies.isEmpty()) {
            System.out.println("No movies available.");
            return;
        }
        String line = line(5, 22, 12, 8, 8);
        String format = "| %-5s | %-22s | %-12s | %-8s | %-8s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "TITLE", "GENRE", "RATING", "MINUTES");
        System.out.println(line);
        for (Movie m : movies) {
            System.out.printf(format, m.id(), cut(m.title(), 22), m.genre(), m.rating(), m.durationMinutes());
        }
        System.out.println(line);
        while (true) {
            System.out.println("0. Back");
            int id = readIntInput("Movie ID: ");
            if (id == 0) {
                return;
            }
            boolean found = movies.stream().anyMatch(m -> m.id() == id);
            if (!found) {
                System.out.println("Movie not found.");
                continue;
            }
            printShowtimes(showtimeDao.getShowtimesByMovie(id));
        }
    }

    public void viewSeats() {
        List<Showtime> showtimes = showtimeDao.getActiveShowtimes();
        printShowtimes(showtimes);
        if (showtimes.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readIntInput("Showtime ID: ");
            if (id == 0) {
                return;
            }
            Showtime showtime = findShowtime(showtimes, id);
            if (showtime == null) {
                System.out.println("Showtime not found.");
                continue;
            }
            printSeatMap(showtime);
            return;
        }
    }

    public void viewConcessionStock() {
        List<ConcessionItem> items = concessionDao.getActiveItems();
        if (items.isEmpty()) {
            System.out.println("No concession items found.");
            return;
        }
        String line = line(5, 18, 10, 8, 6, 6);
        String format = "| %-5s | %-18s | %-10s | %-8s | %-6s | %-6s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "ITEM", "CATEGORY", "PRICE", "STOCK", "ALERT");
        System.out.println(line);
        for (ConcessionItem c : items) {
            String alert = c.stockQty() <= c.reorderLevel() ? "LOW" : "";
            System.out.printf(format, c.id(), cut(c.itemName(), 18), c.category(), String.format("%.2f", c.price()), c.stockQty(), alert);
        }
        System.out.println(line);
    }

    public void createBooking(int userId, int processedBy, String actorRole) {
        List<Showtime> showtimes = showtimeDao.getActiveShowtimes();
        if (showtimes.isEmpty()) {
            System.out.println("No showtimes available.");
            return;
        }
        printShowtimes(showtimes);
        Showtime showtime = null;
        while (showtime == null) {
            System.out.println("0. Back");
            int id = readIntInput("Showtime ID: ");
            if (id == 0) {
                System.out.println("Cancelled.");
                return;
            }
            showtime = findShowtime(showtimes, id);
            if (showtime == null) {
                System.out.println("Showtime not found.");
            }
        }
        printSeatMap(showtime);
        List<String> seats = readSeats(showtime);
        if (seats == null) {
            System.out.println("Cancelled.");
            return;
        }
        List<BookingItem> items = readConcessionItems();
        double ticketTotal = seats.size() * showtime.ticketPrice();
        double concessionTotal = items.stream().mapToDouble(BookingItem::subtotal).sum();
        double grandTotal = ticketTotal + concessionTotal;
        System.out.println();
        System.out.println("Movie: " + showtime.movieTitle());
        System.out.println("Show: " + showtime.showDate() + " " + showtime.startTime() + " Screen " + showtime.screenNo());
        System.out.println("Seats: " + String.join(", ", seats));
        System.out.printf("Tickets: P%.2f%n", ticketTotal);
        System.out.printf("Snacks and Drinks: P%.2f%n", concessionTotal);
        System.out.printf("Total: P%.2f%n", grandTotal);
        if (!readYesNo("Confirm (Y/N): ")) {
            System.out.println("Cancelled.");
            return;
        }
        Booking booking = new Booking(0, userId, showtime.id(), processedBy, String.join(",", seats), seats.size(),
                ticketTotal, concessionTotal, grandTotal, null, "PENDING", null);
        int bookingId = bookingDao.createBooking(booking, items);
        if (bookingId < 0) {
            System.out.println("Booking failed.");
            return;
        }
        System.out.println("Booking created. Booking ID: " + bookingId);
        String target = "";
        if (actorRole.equals("Cashier")) {
            target = userId == processedBy ? " for walk-in customer" : " for Customer " + userId;
        }
        logDao.logAction(processedBy, "BOOKING_CREATED",
                actorRole + " " + processedBy + " created Booking #" + bookingId + target + " - Total: P" + String.format("%.2f", grandTotal));
    }

    public void cancelBooking(List<Booking> candidates, int actorId, String actorRole) {
        printBookings(candidates);
        if (candidates.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readIntInput("Booking ID: ");
            if (id == 0) {
                System.out.println("Cancelled.");
                return;
            }
            Booking booking = findBooking(candidates, id);
            if (booking == null) {
                System.out.println("Booking not found.");
                continue;
            }
            if (!booking.paymentStatus().equals("PENDING")) {
                System.out.println("Only PENDING bookings can be cancelled.");
                return;
            }
            if (bookingDao.cancelBooking(id)) {
                System.out.println("Booking cancelled.");
                logDao.logAction(actorId, "BOOKING_CANCELLED", actorRole + " " + actorId + " cancelled Booking #" + id);
            } else {
                System.out.println("Cancel failed.");
            }
            return;
        }
    }

    public void viewReceipt(List<Booking> candidates) {
        printBookings(candidates);
        if (candidates.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readIntInput("Booking ID: ");
            if (id == 0) {
                return;
            }
            Booking booking = findBooking(candidates, id);
            if (booking == null) {
                System.out.println("Booking not found.");
                continue;
            }
            printReceipt(booking);
            return;
        }
    }

    public void printReceipt(Booking booking) {
        Showtime showtime = showtimeDao.getShowtimeById(booking.showtimeId());
        List<BookingItem> items = bookingDao.getBookingItems(booking.id());
        System.out.println();
        System.out.println("========== CINEPASS RECEIPT ==========");
        System.out.println("Booking #: " + booking.id());
        System.out.println("Date: " + booking.bookingDate());
        System.out.println("Customer ID: " + booking.userId());
        if (showtime != null) {
            System.out.println("Movie: " + showtime.movieTitle());
            System.out.println("Show: " + showtime.showDate() + " " + showtime.startTime() + " Screen " + showtime.screenNo());
        }
        System.out.println("Seats: " + booking.seatNumbers().replace(",", ", "));
        System.out.printf("Tickets (%d x %.2f): %.2f%n", booking.ticketQty(), booking.ticketTotal() / booking.ticketQty(), booking.ticketTotal());
        for (BookingItem item : items) {
            System.out.printf("  %-16s x%-3d %9.2f%n", cut(item.itemName(), 16), item.quantity(), item.subtotal());
        }
        System.out.printf("Snacks and Drinks: %.2f%n", booking.concessionTotal());
        System.out.printf("GRAND TOTAL: %.2f%n", booking.grandTotal());
        System.out.println("Status: " + booking.paymentStatus());
        System.out.println("Payment Method: " + (booking.paymentMethod() == null ? "-" : booking.paymentMethod()));
        System.out.println("======================================");
    }

    public void printBookings(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            System.out.println("No bookings found.");
            return;
        }
        String line = line(5, 8, 10, 14, 10, 10);
        String format = "| %-5s | %-8s | %-10s | %-14s | %-10s | %-10s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "USER", "SHOWTIME", "SEATS", "TOTAL", "STATUS");
        System.out.println(line);
        for (Booking b : bookings) {
            System.out.printf(format, b.id(), b.userId(), b.showtimeId(), cut(b.seatNumbers(), 14),
                    String.format("%.2f", b.grandTotal()), b.paymentStatus());
        }
        System.out.println(line);
    }

    private void printShowtimes(List<Showtime> showtimes) {
        if (showtimes.isEmpty()) {
            System.out.println("No showtimes available.");
            return;
        }
        String line = line(5, 20, 10, 5, 6, 8, 9);
        String format = "| %-5s | %-20s | %-10s | %-5s | %-6s | %-8s | %-9s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "MOVIE", "DATE", "TIME", "SCREEN", "PRICE", "SEATS");
        System.out.println(line);
        for (Showtime s : showtimes) {
            int available = s.totalSeats() - bookingDao.getTakenSeats(s.id()).size();
            System.out.printf(format, s.id(), cut(s.movieTitle(), 20), s.showDate(), s.startTime(), s.screenNo(),
                    String.format("%.2f", s.ticketPrice()), available + "/" + s.totalSeats());
        }
        System.out.println(line);
    }

    private void printSeatMap(Showtime showtime) {
        Set<String> taken = bookingDao.getTakenSeats(showtime.id());
        List<String> seats = allSeats(showtime.totalSeats());
        System.out.println("---------- SCREEN ----------");
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < seats.size(); i++) {
            String seat = seats.get(i);
            row.append(taken.contains(seat) ? "[XX] " : "[" + seat + "] ");
            if ((i + 1) % SEATS_PER_ROW == 0 || i == seats.size() - 1) {
                System.out.println(row.toString().trim());
                row.setLength(0);
            }
        }
        System.out.println("XX = taken");
    }

    private List<String> readSeats(Showtime showtime) {
        Set<String> valid = new HashSet<>(allSeats(showtime.totalSeats()));
        while (true) {
            System.out.println("0. Back");
            System.out.print("Seats (A1,A2): ");
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("0")) {
                return null;
            }
            Set<String> chosen = new LinkedHashSet<>();
            boolean ok = !input.isEmpty();
            if (!ok) {
                System.out.println("Invalid input.");
                continue;
            }
            for (String part : input.split(",")) {
                String seat = part.trim();
                if (!valid.contains(seat)) {
                    System.out.println("Invalid seat: " + (seat.isEmpty() ? "-" : seat));
                    ok = false;
                    break;
                }
                chosen.add(seat);
            }
            if (!ok) {
                continue;
            }
            Set<String> taken = bookingDao.getTakenSeats(showtime.id());
            String unavailable = chosen.stream().filter(taken::contains).findFirst().orElse(null);
            if (unavailable != null) {
                System.out.println("Seat " + unavailable + " is already taken.");
                continue;
            }
            return new ArrayList<>(chosen);
        }
    }

    private List<BookingItem> readConcessionItems() {
        List<BookingItem> selected = new ArrayList<>();
        if (!readYesNo("Add snacks or drinks (Y/N): ")) {
            return selected;
        }
        List<ConcessionItem> menu = concessionDao.getActiveItems();
        viewConcessionStock();
        boolean more = true;
        while (more) {
            System.out.println("0. Done");
            int itemId = readIntInput("Item ID: ");
            if (itemId == 0) {
                break;
            }
            ConcessionItem item = menu.stream().filter(c -> c.id() == itemId).findFirst().orElse(null);
            if (item == null) {
                System.out.println("Item not found.");
                continue;
            }
            int index = -1;
            int already = 0;
            for (int i = 0; i < selected.size(); i++) {
                if (selected.get(i).itemId() == itemId) {
                    index = i;
                    already = selected.get(i).quantity();
                }
            }
            int available = item.stockQty() - already;
            if (available <= 0) {
                System.out.println("Out of stock.");
                continue;
            }
            System.out.println("0. Back");
            int qty = readPositiveInt("Quantity: ");
            if (qty == 0) {
                continue;
            }
            if (qty > available) {
                System.out.println("Only " + available + " left.");
                continue;
            }
            int total = already + qty;
            BookingItem entry = new BookingItem(0, 0, itemId, item.itemName(), total, item.price(), total * item.price());
            if (index >= 0) {
                selected.set(index, entry);
            } else {
                selected.add(entry);
            }
            more = readYesNo("Add another (Y/N): ");
        }
        return selected;
    }

    private List<String> allSeats(int total) {
        List<String> seats = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            char row = (char) ('A' + i / SEATS_PER_ROW);
            seats.add("" + row + (i % SEATS_PER_ROW + 1));
        }
        return seats;
    }

    private Showtime findShowtime(List<Showtime> showtimes, int id) {
        for (Showtime s : showtimes) {
            if (s.id() == id) {
                return s;
            }
        }
        return null;
    }

    private Booking findBooking(List<Booking> bookings, int id) {
        for (Booking b : bookings) {
            if (b.id() == id) {
                return b;
            }
        }
        return null;
    }

    private String line(int... widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : widths) {
            sb.append("-".repeat(w + 2)).append("+");
        }
        return sb.toString();
    }

    private String cut(String text, int max) {
        return text.length() > max ? text.substring(0, max) : text;
    }

    private int readIntInput(String prompt) {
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
            int value = readIntInput(prompt);
            if (value >= 0) {
                return value;
            }
            System.out.println("Invalid input.");
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("Y")) {
                return true;
            }
            if (input.equals("N")) {
                return false;
            }
            System.out.println("Invalid input.");
        }
    }
}
