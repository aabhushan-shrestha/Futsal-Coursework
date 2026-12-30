package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.util.Format;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import javax.swing.SwingConstants;

// Screen 8: the admin dashboard with totals, a bar chart and recent bookings.
public class AdminDashboardPanel extends Screen {

    private boolean monthly = false; // false = weekly view, true = monthly view

    public AdminDashboardPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("Dashboard");

        title("Admin dashboard", 238, 76, 300);
        var topButtons = mark();
        button("Add booking", 672, 70, 134, 44, true, e -> frame.openBookingForm(null));
        button("Manage bookings", 818, 70, 171, 44, false, e -> frame.show(MainFrame.BOOKINGS));
        button("Manage customers", 1001, 70, 181, 44, false, e -> frame.show(MainFrame.CUSTOMERS));
        right(topButtons);

        buildStatCards();

        // The chart and the recent-bookings card spread to the two edges.
        beginRow();
        var chartMark = mark();
        buildChartCard();
        item(chartMark);
        var recentMark = mark();
        buildRecentCard();
        item(recentMark);
        endGrid();
    }

    private void buildStatCards() {
        int weekCount = app.bookingsThisWeek().size();
        int weekValue = 0;
        for (Booking b : app.bookingsThisWeek()) {
            weekValue += b.getPrice();
        }
        YearMonth thisMonth = YearMonth.now();

        beginRow();
        var m1 = mark();
        statCard(238, 132, 176, 115, "Total bookings",
                String.valueOf(app.totalBookings()), weekCount + " this week");
        item(m1);
        var m2 = mark();
        statCard(430, 132, 176, 115, "Customers",
                String.valueOf(app.getCustomers().size()),
                app.customersWhoBooked() + " have booked");
        item(m2);
        var m3 = mark();
        statCard(622, 132, 176, 115, "Booked this week",
                Format.rs(weekValue), plural(weekCount, "booking"));
        item(m3);
        var m4 = mark();
        statCard(814, 132, 176, 115, "Booked in " + Format.month(LocalDate.now()),
                Format.rs(app.valueInMonth(thisMonth)), plural(app.countInMonth(thisMonth), "booking"));
        item(m4);
        var m5 = mark();
        statCard(1006, 132, 176, 115, "Outstanding",
                Format.rs(app.outstandingValue()), plural(app.outstandingCount(), "booking"));
        item(m5);
        endGrid();
    }

    private void buildChartCard() {
        card(238, 265, 560, 320);
        heading(monthly ? "Value of bookings by month" : "Value of bookings by week", 259, 287, 400);

        button("Weekly", 259, 322, 84, 44, !monthly, e -> {
            monthly = false;
            onShow();
        });
        button("Monthly", 352, 322, 90, 44, monthly, e -> {
            monthly = true;
            onShow();
        });

        BarChart chart = new BarChart(scale());
        chart.setData(monthly ? app.monthlyChart() : app.weeklyChart());
        chart.setBounds(rx(255), ry(395), sv(530), sv(165));
        front(chart);
    }

    private void buildRecentCard() {
        card(815, 265, 367, 320);
        heading("Recently added", 836, 287, 300);

        List<Booking> recent = app.getRecentlyAdded();
        if (recent.isEmpty()) {
            muted("No bookings added yet.", 836, 334, 300);
            return;
        }
        int y = 334;
        for (Booking b : recent) {
            divider(836, y - 13, 325);
            bold(b.getCustomer().getName(), 836, y, 200);
            label(b.getCourt().getName() + ", " + Format.dateShort(b.getDate()),
                    836, y, 325, 17, java.awt.Font.PLAIN, 14, Theme.GREY_TEXT, SwingConstants.RIGHT);
            y += 41;
        }
    }
}
