package com.cinepass.ui;

import com.cinepass.dao.ActivityLogDao;
import com.cinepass.dao.BookingDao;
import com.cinepass.dao.ConcessionDao;
import com.cinepass.dao.MovieDao;
import com.cinepass.dao.ReportDao;
import com.cinepass.dao.ShowtimeDao;
import com.cinepass.dao.UserDao;
import com.cinepass.model.ActivityLog;
import com.cinepass.model.User;

import java.util.List;
import java.util.Scanner;

public class AdminMenu {
    private final UserDao userDao;
    private final ActivityLogDao logDao;
    private final BookingDao bookingDao;
    private final BookingFlow bookingFlow;
    private final Scanner scanner;
    private final User currentAdmin;
    private final MovieMenu movieMenu;
    private final ShowtimeMenu showtimeMenu;
    private final ConcessionMenu concessionMenu;
    private final ReportMenu reportMenu;

    public AdminMenu(UserDao userDao, ActivityLogDao logDao, BookingDao bookingDao, MovieDao movieDao,
                     ShowtimeDao showtimeDao, ConcessionDao concessionDao, ReportDao reportDao,
                     BookingFlow bookingFlow, Scanner scanner, User currentAdmin) {
        this.userDao = userDao;
        this.logDao = logDao;
        this.bookingDao = bookingDao;
        this.bookingFlow = bookingFlow;
        this.scanner = scanner;
        this.currentAdmin = currentAdmin;
        this.movieMenu = new MovieMenu(movieDao, logDao, scanner, currentAdmin);
        this.showtimeMenu = new ShowtimeMenu(showtimeDao, movieDao, logDao, scanner, currentAdmin);
        this.concessionMenu = new ConcessionMenu(concessionDao, logDao, scanner, currentAdmin);
        this.reportMenu = new ReportMenu(reportDao, concessionDao, scanner);
    }

    public void start() {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("=== Admin Menu ===");
            System.out.println("1. User Management");
            System.out.println("2. Movie Management");
            System.out.println("3. Showtime Management");
            System.out.println("4. Concession Management");
            System.out.println("5. Bookings and Receipts");
            System.out.println("6. Reports");
            System.out.println("7. View System Audit Logs");
            System.out.println("8. Logout");
            int choice = readInt("Choose: ");
            switch (choice) {
                case 1 -> userMenu();
                case 2 -> movieMenu.start();
                case 3 -> showtimeMenu.start();
                case 4 -> concessionMenu.start();
                case 5 -> bookingFlow.viewReceipt(bookingDao.getAllBookings());
                case 6 -> reportMenu.start();
                case 7 -> auditLogMenu();
                case 8 -> {
                    System.out.println("Logged out.");
                    running = false;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void userMenu() {
        while (true) {
            System.out.println();
            System.out.println("=== User Management ===");
            System.out.println("1. View All Users");
            System.out.println("2. View Pending Registrations");
            System.out.println("3. Approve User");
            System.out.println("4. Update User");
            System.out.println("5. Deactivate User");
            System.out.println("6. Back");
            int choice = readInt("Choose: ");
            switch (choice) {
                case 1 -> printUsers(userDao.getAllUsers());
                case 2 -> printUsers(userDao.getPendingUsers());
                case 3 -> approveUser();
                case 4 -> updateUser();
                case 5 -> deactivateUser();
                case 6 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void approveUser() {
        List<User> pending = userDao.getPendingUsers();
        printUsers(pending);
        if (pending.isEmpty()) {
            return;
        }
        while (true) {
            System.out.println("0. Back");
            int id = readInt("User ID: ");
            if (id == 0) {
                return;
            }
            boolean found = pending.stream().anyMatch(u -> u.id() == id);
            if (!found) {
                System.out.println("User ID not found in pending list.");
                continue;
            }
            if (userDao.approveUser(id)) {
                System.out.println("User approved successfully.");
                logDao.logAction(currentAdmin.id(), "USER_APPROVED", "Admin " + currentAdmin.id() + " approved account for User ID " + id);
            } else {
                System.out.println("Approval failed.");
            }
            return;
        }
    }

    private void updateUser() {
        List<User> users = userDao.getAllUsers();
        printUsers(users);
        while (true) {
            System.out.println("0. Back");
            int id = readInt("User ID: ");
            if (id == 0) {
                return;
            }
            if (id == currentAdmin.id()) {
                System.out.println("WARNING: Modifying the currently active admin account is restricted.");
                continue;
            }
            boolean found = users.stream().anyMatch(u -> u.id() == id);
            if (!found) {
                System.out.println("User ID not found.");
                continue;
            }
            System.out.println("0. Back");
            String role = readValidRole();
            if (role == null) {
                return;
            }
            System.out.println("0. Back");
            String status = readValidStatus();
            if (status == null) {
                return;
            }
            if (userDao.updateUserRoleAndStatus(id, role, status)) {
                System.out.println("User updated successfully.");
                logDao.logAction(currentAdmin.id(), "USER_UPDATED", "Admin " + currentAdmin.id() + " changed User " + id + " to " + role + ", " + status);
            } else {
                System.out.println("Update failed.");
            }
            return;
        }
    }

    private void deactivateUser() {
        List<User> users = userDao.getAllUsers();
        printUsers(users);
        while (true) {
            System.out.println("0. Back");
            int id = readInt("User ID: ");
            if (id == 0) {
                return;
            }
            if (id == currentAdmin.id()) {
                System.out.println("WARNING: Modifying the currently active admin account is restricted.");
                continue;
            }
            User target = users.stream().filter(u -> u.id() == id).findFirst().orElse(null);
            if (target == null) {
                System.out.println("User ID not found.");
                continue;
            }
            if (target.status().equals("INACTIVE")) {
                System.out.println("User is already inactive.");
                return;
            }
            if (userDao.deactivateUser(id)) {
                System.out.println("User deactivated.");
                logDao.logAction(currentAdmin.id(), "USER_DEACTIVATED", "Admin " + currentAdmin.id() + " deactivated User " + id);
            } else {
                System.out.println("Deactivation failed.");
            }
            return;
        }
    }

    private void auditLogMenu() {
        while (true) {
            System.out.println();
            System.out.println("=== System Audit Logs ===");
            System.out.println("1. View All System Logs");
            System.out.println("2. Filter Logs by User ID");
            System.out.println("3. Back");
            int choice = readInt("Choose: ");
            switch (choice) {
                case 1 -> printLogs(logDao.getAllLogs());
                case 2 -> filterLogs();
                case 3 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void filterLogs() {
        System.out.println("0. Back");
        int id = readInt("User ID: ");
        if (id == 0) {
            return;
        }
        printLogs(logDao.getLogsByUserId(id));
    }

    private String readValidRole() {
        while (true) {
            System.out.print("Role: ");
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("0")) {
                return null;
            }
            if (input.equals("ADMIN") || input.equals("CASHIER") || input.equals("CUSTOMER")) {
                return input;
            }
            System.out.println("Invalid role.");
        }
    }

    private String readValidStatus() {
        while (true) {
            System.out.print("Status: ");
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("0")) {
                return null;
            }
            if (input.equals("APPROVED") || input.equals("PENDING")) {
                return input;
            }
            System.out.println("Invalid status.");
        }
    }

    private void printUsers(List<User> users) {
        if (users.isEmpty()) {
            System.out.println("No users found.");
            return;
        }
        String line = "+-------+-----------------+--------------+------------+";
        System.out.println(line);
        System.out.printf("| %-5s | %-15s | %-12s | %-10s |%n", "ID", "USERNAME", "ROLE", "STATUS");
        System.out.println(line);
        for (User u : users) {
            System.out.printf("| %-5s | %-15s | %-12s | %-10s |%n", u.id(), u.username(), u.roles(), u.status());
        }
        System.out.println(line);
    }

    private void printLogs(List<ActivityLog> logs) {
        if (logs.isEmpty()) {
            System.out.println("No activity logs found.");
            return;
        }
        String line = "+" + "-".repeat(7) + "+" + "-".repeat(10) + "+" + "-".repeat(20) + "+" + "-".repeat(37) + "+" + "-".repeat(22) + "+";
        String format = "| %-5s | %-8s | %-18s | %-35.35s | %-20s |%n";
        System.out.println(line);
        System.out.printf(format, "ID", "USER ID", "ACTION TYPE", "DESCRIPTION", "TIMESTAMP");
        System.out.println(line);
        for (ActivityLog l : logs) {
            System.out.printf(format, l.logId(), l.userId(), l.actionType(), l.description(), l.timestamp());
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
}
