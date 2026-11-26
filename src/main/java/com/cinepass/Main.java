package com.cinepass;

import com.cinepass.dao.ActivityLogDao;
import com.cinepass.dao.BookingDao;
import com.cinepass.dao.ConcessionDao;
import com.cinepass.dao.DatabaseInitializer;
import com.cinepass.dao.MovieDao;
import com.cinepass.dao.ReportDao;
import com.cinepass.dao.ShowtimeDao;
import com.cinepass.dao.UserDao;
import com.cinepass.ui.Authentication;
import com.cinepass.ui.BookingFlow;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        DatabaseInitializer.initialize();
        UserDao userDao = new UserDao();
        ActivityLogDao logDao = new ActivityLogDao();
        BookingDao bookingDao = new BookingDao();
        MovieDao movieDao = new MovieDao();
        ShowtimeDao showtimeDao = new ShowtimeDao();
        ConcessionDao concessionDao = new ConcessionDao();
        ReportDao reportDao = new ReportDao();
        Scanner scanner = new Scanner(System.in);
        BookingFlow bookingFlow = new BookingFlow(movieDao, showtimeDao, concessionDao, bookingDao, logDao, scanner);
        new Authentication(userDao, logDao, bookingDao, movieDao, showtimeDao, concessionDao, reportDao, bookingFlow, scanner).start();
        scanner.close();
    }
}
