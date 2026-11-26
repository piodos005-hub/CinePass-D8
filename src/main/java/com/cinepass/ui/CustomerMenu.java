package com.cinepass.ui;

import com.cinepass.dao.ActivityLogDao;
import com.cinepass.dao.BookingDao;
import com.cinepass.dao.UserDao;
import com.cinepass.model.User;

import java.util.Scanner;

public class CustomerMenu {
    private final UserDao userDao;
    private final BookingDao bookingDao;
    private final ActivityLogDao logDao;
    private final BookingFlow bookingFlow;
    private final Scanner scanner;
    private final User currentCustomer;

    public CustomerMenu(UserDao userDao, BookingDao bookingDao, ActivityLogDao logDao, BookingFlow bookingFlow, Scanner scanner, User currentCustomer) {
        this.userDao = userDao;
        this.bookingDao = bookingDao;
        this.logDao = logDao;
        this.bookingFlow = bookingFlow;
        this.scanner = scanner;
        this.currentCustomer = currentCustomer;
    }

    public void start() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("=== Customer Menu ===");
            System.out.println("1. Browse Movies and Showtimes");
            System.out.println("2. View Available Seats");
            System.out.println("3. Reserve Seats");
            System.out.println("4. My Booking History");
            System.out.println("5. View Receipt");
            System.out.println("6. Cancel My Booking");
            System.out.println("7. Change Password");
            System.out.println("8. Logout");
            int choice = readIntInput("Choose: ");
            switch (choice) {
                case 1 -> bookingFlow.browseMovies();
                case 2 -> bookingFlow.viewSeats();
                case 3 -> bookingFlow.createBooking(currentCustomer.id(), currentCustomer.id(), "Customer");
                case 4 -> bookingFlow.printBookings(bookingDao.getBookingsByUserId(currentCustomer.id()));
                case 5 -> bookingFlow.viewReceipt(bookingDao.getBookingsByUserId(currentCustomer.id()));
                case 6 -> bookingFlow.cancelBooking(bookingDao.getBookingsByUserId(currentCustomer.id()), currentCustomer.id(), "Customer");
                case 7 -> changePassword();
                case 8 -> {
                    System.out.println("Logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void changePassword() {
        System.out.print("Current Password: ");
        String current = scanner.nextLine().trim();
        if (userDao.login(currentCustomer.username(), current) == null) {
            System.out.println("Incorrect password.");
            return;
        }
        System.out.print("New Password: ");
        String newPassword = scanner.nextLine().trim();
        if (newPassword.isEmpty()) {
            System.out.println("Password is required.");
            return;
        }
        if (userDao.updatePassword(currentCustomer.id(), newPassword)) {
            System.out.println("Password changed.");
            logDao.logAction(currentCustomer.id(), "PASSWORD_CHANGED", "User " + currentCustomer.username() + " (ID: " + currentCustomer.id() + ") changed password.");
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
}
