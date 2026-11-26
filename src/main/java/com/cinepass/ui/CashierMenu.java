package com.cinepass.ui;

import com.cinepass.dao.ActivityLogDao;
import com.cinepass.dao.BookingDao;
import com.cinepass.dao.UserDao;
import com.cinepass.model.Booking;
import com.cinepass.model.User;

import java.util.List;
import java.util.Scanner;

public class CashierMenu {
    private final UserDao userDao;
    private final BookingDao bookingDao;
    private final ActivityLogDao logDao;
    private final BookingFlow bookingFlow;
    private final Scanner scanner;
    private final User currentCashier;

    public CashierMenu(UserDao userDao, BookingDao bookingDao, ActivityLogDao logDao, BookingFlow bookingFlow, Scanner scanner, User currentCashier) {
        this.userDao = userDao;
        this.bookingDao = bookingDao;
        this.logDao = logDao;
        this.bookingFlow = bookingFlow;
        this.scanner = scanner;
        this.currentCashier = currentCashier;
    }

    public void start() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("=== Cashier Menu ===");
            System.out.println("1. Browse Movies and Showtimes");
            System.out.println("2. View Seat Availability");
            System.out.println("3. View Concession Stock");
            System.out.println("4. Create Booking");
            System.out.println("5. Record Payment");
            System.out.println("6. Print Receipt");
            System.out.println("7. Cancel Booking");
            System.out.println("8. View Bookings");
            System.out.println("9. Daily Sales Summary");
            System.out.println("10. Change Password");
            System.out.println("11. Logout");
            int choice = readIntInput("Choose: ");
            switch (choice) {
                case 1 -> bookingFlow.browseMovies();
                case 2 -> bookingFlow.viewSeats();
                case 3 -> bookingFlow.viewConcessionStock();
                case 4 -> createBooking();
                case 5 -> recordPayment();
                case 6 -> bookingFlow.viewReceipt(bookingDao.getAllBookings());
                case 7 -> bookingFlow.cancelBooking(bookingDao.getAllBookings(), currentCashier.id(), "Cashier");
                case 8 -> bookingFlow.printBookings(bookingDao.getAllBookings());
                case 9 -> dailySales();
                case 10 -> changePassword();
                case 11 -> {
                    System.out.println("Logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void createBooking() {
        int userId = currentCashier.id();
        if (!readYesNo("Walk-in (Y/N): ")) {
            User customer = null;
            while (customer == null) {
                System.out.println("0. Back");
                int customerId = readIntInput("Customer ID: ");
                if (customerId == 0) {
                    System.out.println("Cancelled.");
                    return;
                }
                User found = userDao.getUserById(customerId);
                if (found == null || !found.roles().equals("CUSTOMER") || !found.status().equals("APPROVED")) {
                    System.out.println("Approved customer not found.");
                } else {
                    customer = found;
                }
            }
            userId = customer.id();
        }
        bookingFlow.createBooking(userId, currentCashier.id(), "Cashier");
    }

    private void recordPayment() {
        List<Booking> pending = bookingDao.getAllBookings().stream()
                .filter(b -> b.paymentStatus().equals("PENDING"))
                .toList();
        bookingFlow.printBookings(pending);
        if (pending.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readIntInput("Booking ID: ");
            if (id == 0) {
                System.out.println("Cancelled.");
                return;
            }
            Booking booking = pending.stream().filter(b -> b.id() == id).findFirst().orElse(null);
            if (booking == null) {
                System.out.println("Pending booking not found.");
                continue;
            }
            double due = booking.grandTotal();
            System.out.printf("Amount Due: P%.2f%n", due);
            double cash;
            while (true) {
                System.out.println("0. Back");
                cash = readPositiveDouble("Cash Received: ");
                if (cash == 0) {
                    System.out.println("Cancelled.");
                    return;
                }
                if (cash >= due) {
                    break;
                }
                System.out.println("Insufficient cash.");
            }
            if (bookingDao.recordPayment(id, currentCashier.id(), "CASH")) {
                System.out.println("Payment recorded.");
                System.out.printf("Change: P%.2f%n", cash - due);
                logDao.logAction(currentCashier.id(), "PAYMENT_RECORDED",
                        "Updated Booking #" + id + " status from PENDING to PAID (Cash P" + String.format("%.2f", due) + ")");
                bookingFlow.printReceipt(bookingDao.getBookingById(id));
            } else {
                System.out.println("Payment failed.");
            }
            return;
        }
    }

    private void dailySales() {
        double[] summary = bookingDao.getTodaySummary(currentCashier.id());
        System.out.println("Daily Sales Summary");
        System.out.println("Paid Bookings: " + (int) summary[0]);
        System.out.printf("Ticket Sales: P%.2f%n", summary[1]);
        System.out.printf("Concession Sales: P%.2f%n", summary[2]);
        System.out.printf("Total Sales: P%.2f%n", summary[3]);
    }

    private void changePassword() {
        System.out.print("Current Password: ");
        String current = scanner.nextLine().trim();
        if (userDao.login(currentCashier.username(), current) == null) {
            System.out.println("Incorrect password.");
            return;
        }
        System.out.print("New Password: ");
        String newPassword = scanner.nextLine().trim();
        if (newPassword.isEmpty()) {
            System.out.println("Password is required.");
            return;
        }
        if (userDao.updatePassword(currentCashier.id(), newPassword)) {
            System.out.println("Password changed.");
            logDao.logAction(currentCashier.id(), "PASSWORD_CHANGED", "User " + currentCashier.username() + " (ID: " + currentCashier.id() + ") changed password.");
        } else {
            System.out.println("Password change failed.");
        }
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
