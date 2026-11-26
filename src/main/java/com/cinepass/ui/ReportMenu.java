package com.cinepass.ui;

import com.cinepass.dao.ConcessionDao;
import com.cinepass.dao.ReportDao;
import com.cinepass.model.ConcessionItem;
import com.cinepass.model.OccupancyRow;
import com.cinepass.model.ReportRow;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class ReportMenu {
    private final ReportDao reportDao;
    private final ConcessionDao concessionDao;
    private final Scanner scanner;

    public ReportMenu(ReportDao reportDao, ConcessionDao concessionDao, Scanner scanner) {
        this.reportDao = reportDao;
        this.concessionDao = concessionDao;
        this.scanner = scanner;
    }

    public void start() {
        while (true) {
            System.out.println();
            System.out.println("=== Reports ===");
            System.out.println("1. Daily Sales Summary");
            System.out.println("2. Monthly Sales Summary");
            System.out.println("3. Sales Summary by Date Range");
            System.out.println("4. Movie Occupancy Report");
            System.out.println("5. Low Stock Alert");
            System.out.println("6. Back");
            int choice = readInt("Choose: ");
            switch (choice) {
                case 1 -> dailySales();
                case 2 -> monthlySales();
                case 3 -> rangeSales();
                case 4 -> occupancyReport();
                case 5 -> lowStockAlert();
                case 6 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void dailySales() {
        System.out.println("0. Back");
        LocalDate date = readDate("Date (YYYY-MM-DD): ");
        if (date == null) {
            return;
        }
        salesSummary(date, date);
    }

    private void monthlySales() {
        System.out.println("0. Back");
        YearMonth month = readMonth("Month (YYYY-MM): ");
        if (month == null) {
            return;
        }
        salesSummary(month.atDay(1), month.atEndOfMonth());
    }

    private void rangeSales() {
        System.out.println("0. Back");
        LocalDate from = readDate("From (YYYY-MM-DD): ");
        if (from == null) {
            return;
        }
        LocalDate to = readDate("To (YYYY-MM-DD): ");
        if (to == null) {
            return;
        }
        if (to.isBefore(from)) {
            System.out.println("Invalid date range.");
            return;
        }
        salesSummary(from, to);
    }

    private void salesSummary(LocalDate from, LocalDate to) {
        String start = from.toString();
        String end = to.toString();
        System.out.println();
        System.out.println("=== Sales Summary: " + start + " to " + end + " ===");
        System.out.println("Tickets Sold per Movie");
        printRows("MOVIE", "TICKETS", reportDao.getTicketSalesByMovie(start, end), true);
        System.out.println("Concession Sales (Best Sellers First)");
        printRows("ITEM", "QTY", reportDao.getConcessionSalesByItem(start, end), true);
        double[] gross = reportDao.getGrossSales(start, end);
        System.out.printf("Ticket Revenue: P%.2f%n", gross[0]);
        System.out.printf("Concession Revenue: P%.2f%n", gross[1]);
        System.out.printf("Gross Sales: P%.2f%n", gross[2]);
        System.out.println("Bookings by Status");
        printRows("STATUS", "COUNT", reportDao.getBookingCountByStatus(start, end), false);
        lowStockAlert();
    }

    private void occupancyReport() {
        List<OccupancyRow> rows = reportDao.getOccupancy();
        if (rows.isEmpty()) {
            System.out.println("No showtimes found.");
            return;
        }
        String line = line(5, 20, 10, 5, 5, 5, 7);
        String format = "| %-5s | %-20.20s | %-10s | %-5s | %-5s | %-5s | %-7s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "MOVIE", "DATE", "TIME", "SOLD", "TOTAL", "OCC %");
        System.out.println(line);
        Map<String, Integer> byMovie = new LinkedHashMap<>();
        for (OccupancyRow r : rows) {
            double percent = r.totalSeats() > 0 ? r.sold() * 100.0 / r.totalSeats() : 0;
            System.out.printf(format, r.showtimeId(), r.movieTitle(), r.showDate(), r.startTime(),
                    r.sold(), r.totalSeats(), String.format("%.1f", percent));
            byMovie.merge(r.movieTitle(), r.sold(), Integer::sum);
        }
        System.out.println(line);
        System.out.println("Most Watched Movies");
        String movieLine = line(22, 10);
        System.out.println(movieLine);
        System.out.printf("| %-22s | %-10s |%n", "MOVIE", "SEATS SOLD");
        System.out.println(movieLine);
        byMovie.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .forEach(e -> System.out.printf("| %-22.22s | %-10s |%n", e.getKey(), e.getValue()));
        System.out.println(movieLine);
    }

    private void lowStockAlert() {
        List<ConcessionItem> items = concessionDao.getLowStockItems();
        System.out.println("Low Stock Alert");
        if (items.isEmpty()) {
            System.out.println("No low stock items.");
            return;
        }
        String line = line(5, 18, 6, 7);
        String format = "| %-5s | %-18.18s | %-6s | %-7s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "ITEM", "STOCK", "REORDER");
        System.out.println(line);
        for (ConcessionItem c : items) {
            System.out.printf(format, c.id(), c.itemName(), c.stockQty(), c.reorderLevel());
        }
        System.out.println(line);
    }

    private void printRows(String labelHeader, String countHeader, List<ReportRow> rows, boolean showAmount) {
        if (rows.isEmpty()) {
            System.out.println("No data.");
            return;
        }
        if (showAmount) {
            String line = line(22, 8, 12);
            String format = "| %-22.22s | %-8s | %-12s |%n";
            System.out.println(line);
            System.out.printf(format, labelHeader, countHeader, "REVENUE");
            System.out.println(line);
            for (ReportRow r : rows) {
                System.out.printf(format, r.label(), r.count(), String.format("%.2f", r.amount()));
            }
            System.out.println(line);
        } else {
            String line = line(22, 8);
            String format = "| %-22.22s | %-8s |%n";
            System.out.println(line);
            System.out.printf(format, labelHeader, countHeader);
            System.out.println(line);
            for (ReportRow r : rows) {
                System.out.printf(format, r.label(), r.count());
            }
            System.out.println(line);
        }
    }

    private String line(int... widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : widths) {
            sb.append("-".repeat(w + 2)).append("+");
        }
        return sb.toString();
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

    private YearMonth readMonth(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.equals("0")) {
                return null;
            }
            try {
                return YearMonth.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid month.");
            }
        }
    }
}
