package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Court;
import futsal.util.Format;

import java.time.LocalDate;
import java.util.ArrayList;
import javax.swing.SwingConstants;

// Screen 3: the admin's home page with a summary of today and the courts.
public class AdminHomePanel extends Screen {

    public AdminHomePanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("Home");

        title("Welcome, Admin", 238, 76, 300);
        var topButtons = mark();
        button("Add a booking", 867, 70, 146, 44, true, e -> frame.openBookingForm(null));
        button("Add a customer", 1026, 70, 156, 44, false, e -> frame.openCustomerForm(null));
        right(topButtons); // keep the action buttons at the top-right corner

        LocalDate today = LocalDate.now();
        muted("Booking summary as of " + Format.dateLong(today), 238, 133, 400);

        // Top row of four summary cards, all worked out from the records.
        int paid = app.sumByStatus(Booking.PAID);
        int booked = app.totalBookedValue();
        beginRow();
        var c1 = mark();
        statCard(238, 170, 224, 115, "Bookings today",
                String.valueOf(app.bookingsOn(today).size()),
                plural(app.hoursOn(today), "hour") + " of play");
        item(c1);
        var c2 = mark();
        statCard(478, 170, 224, 115, "Total bookings",
                String.valueOf(app.totalBookings()),
                "on " + plural(app.getCourts().size(), "court"));
        item(c2);
        var c3 = mark();
        statCard(718, 170, 224, 115, "Payments received",
                Format.rs(paid), "of " + Format.rs(booked) + " booked");
        item(c3);
        var c4 = mark();
        statCard(958, 170, 224, 115, "Outstanding",
                Format.rs(app.outstandingValue()),
                plural(app.outstandingCount(), "booking"));
        item(c4);
        endGrid();

        // The two big cards below spread to the left and right of the window.
        beginRow();
        var left = mark();
        buildTodayCard(today);
        item(left);
        var rightCard = mark();
        buildByCourtCard();
        item(rightCard);
        endGrid();
    }

    // The left card: today's games, with a link to the full list.
    private void buildTodayCard(LocalDate today) {
        card(238, 302, 464, 241);
        heading("Today", 259, 324, 200);
        divider(259, 358, 422);

        ArrayList<Booking> todays = app.bookingsOn(today);
        if (todays.isEmpty()) {
            muted("No bookings today yet.", 259, 372, 400);
        } else {
            int y = 372;
            int shown = 0;
            for (Booking b : todays) {
                if (shown == 2) {
                    break; // the card has room for two; the rest are in the list
                }
                bold(b.getCustomer().getName(), 259, y, 240);
                label(b.getCourt().getName() + ", " + Format.timeRange(b.getStartTime(), b.getEndTime()),
                        423, y, 258, 17, java.awt.Font.PLAIN, 14, Theme.GREY_TEXT, SwingConstants.RIGHT);
                if (shown == 0 && todays.size() > 1) {
                    divider(259, y + 26, 422);
                }
                y += 40;
                shown++;
            }
        }

        button("View all bookings", 259, 455, 169, 44, false, e -> frame.show(MainFrame.BOOKINGS));
    }

    // The right card: how many bookings each court has.
    private void buildByCourtCard() {
        card(718, 302, 464, 241);
        heading("Bookings by court", 739, 324, 300);

        int y = 372;
        boolean first = true;
        for (Court court : app.getCourts()) {
            divider(739, y - 14, 422);
            bold(court.getName(), 739, y, 200);
            int count = app.bookingCountForCourt(court);
            label(plural(count, "booking"), 739, y, 422, 17,
                    java.awt.Font.PLAIN, 14, Theme.GREY_TEXT, SwingConstants.RIGHT);
            y += 41;
            first = false;
        }
        if (app.getCourts().isEmpty()) {
            muted("No courts yet.", 739, 372, 300);
        }
    }
}
