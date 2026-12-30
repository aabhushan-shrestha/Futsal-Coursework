package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Customer;
import futsal.util.Algorithms;
import futsal.util.Format;

import java.time.LocalDate;
import java.util.ArrayList;
import javax.swing.SwingConstants;

// Screen 4: the customer's own dashboard.
public class CustomerDashboardPanel extends Screen {

    public CustomerDashboardPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("My dashboard");

        Customer me = app.getCurrentCustomer();
        if (me == null) {
            title("Welcome", 238, 76, 300);
            return;
        }

        title("Welcome, " + app.getCurrentFirstName(), 238, 76, 400);
        var topBtn = mark();
        button("Book a court", 1049, 70, 133, 44, true, e -> frame.show(MainFrame.BOOK));
        right(topBtn);

        ArrayList<Booking> upcoming = upcoming(me);
        ArrayList<Booking> past = past(me);

        // Work out the "to pay" figure first (used by the third card).
        int toPay = 0;
        ArrayList<Booking> unpaid = new ArrayList<>();
        for (Booking b : me.getBookings()) {
            if (!Booking.PAID.equals(b.getPaymentStatus())) {
                toPay += b.getPrice();
                unpaid.add(b);
            }
        }
        String payNote = unpaid.isEmpty() ? "Nothing to pay"
                : (unpaid.size() == 1 ? "Booking " + unpaid.get(0).getId()
                : plural(unpaid.size(), "booking"));

        // Three summary cards spread across the width.
        beginRow();
        var d1 = mark();
        if (upcoming.isEmpty()) {
            statCard(238, 132, 304, 115, "Next game", "None", "No upcoming games");
        } else {
            Booking next = upcoming.get(0);
            statCard(238, 132, 304, 115, "Next game",
                    Format.dateShort(next.getDate()) + ", " + Format.time(next.getStartTime()),
                    next.getCourt().getName());
        }
        item(d1);
        var d2 = mark();
        statCard(558, 132, 304, 115, "My bookings", String.valueOf(me.getBookings().size()),
                upcoming.size() + " coming up, " + past.size() + " played");
        item(d2);
        var d3 = mark();
        statCard(878, 132, 304, 115, "To pay", Format.rs(toPay), payNote);
        item(d3);
        endGrid();

        // The two big cards below spread to the edges.
        beginRow();
        var finishMark = mark();
        buildFinishCard(upcoming);
        item(finishMark);
        var pastMark = mark();
        buildPastCard(past);
        item(pastMark);
        endGrid();
    }

    private void buildFinishCard(ArrayList<Booking> upcoming) {
        card(238, 265, 560, 284);
        heading("Finish your booking", 259, 287, 300);
        divider(259, 320, 518);

        // The booking to focus on: the next one that is not fully paid.
        Booking focus = null;
        for (Booking b : upcoming) {
            if (!Booking.PAID.equals(b.getPaymentStatus())) {
                focus = b;
                break;
            }
        }
        if (focus == null && !upcoming.isEmpty()) {
            focus = upcoming.get(0);
        }

        if (focus == null) {
            muted("You have no upcoming bookings. Book a court to get started.", 259, 345, 480);
            button("Book a court", 259, 385, 169, 44, true, e -> frame.show(MainFrame.BOOK));
            return;
        }

        final Booking b = focus;
        bold("1. Choose a court and time", 259, 337, 260);
        muted(b.getCourt().getName() + ", " + Format.dateShort(b.getDate()) + ", "
                + Format.timeRange(b.getStartTime(), b.getEndTime()), 259, 360, 360);
        button("View booking", 637, 335, 141, 44, false, e -> frame.show(MainFrame.MY_BOOKINGS));
        divider(259, 390, 518);

        bold("2. Pay for the booking", 259, 406, 260);
        if (Booking.UNPAID.equals(b.getPaymentStatus())) {
            muted(Format.rs(b.getPrice()) + " to pay", 259, 429, 300);
            button("Pay", 709, 404, 69, 44, true, e -> frame.openPay(b));
        } else if (Booking.WAITING.equals(b.getPaymentStatus())) {
            muted("Payment sent, waiting for confirmation", 259, 429, 400);
        } else {
            muted("Paid", 259, 429, 300);
        }
        divider(259, 458, 518);

        bold("3. Payment is confirmed", 259, 474, 260);
        if (Booking.PAID.equals(b.getPaymentStatus())) {
            muted("Your game is fully booked. Enjoy!", 259, 497, 400);
        } else {
            muted("Starts after the centre confirms your payment", 259, 497, 400);
        }
    }

    private void buildPastCard(ArrayList<Booking> past) {
        card(815, 265, 367, 284);
        heading("Past games", 836, 287, 300);

        if (past.isEmpty()) {
            muted("No past games yet.", 836, 334, 300);
            return;
        }
        int y = 334;
        int shown = 0;
        for (Booking b : past) {
            if (shown == 4) {
                break;
            }
            divider(836, y - 13, 325);
            bold(b.getCourt().getName(), 836, y, 200);
            label(Format.dateShort(b.getDate()), 836, y, 325, 17,
                    java.awt.Font.PLAIN, 14, Theme.GREY_TEXT, SwingConstants.RIGHT);
            y += 41;
            shown++;
        }
    }

    // Upcoming bookings (today or later), earliest first.
    private ArrayList<Booking> upcoming(Customer me) {
        ArrayList<Booking> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Booking b : me.getBookings()) {
            if (!b.getDate().isBefore(today)) {
                list.add(b);
            }
        }
        Algorithms.mergeSort(list, Algorithms.SortField.DATE, false);
        return list;
    }

    // Past bookings (before today), most recent first.
    private ArrayList<Booking> past(Customer me) {
        ArrayList<Booking> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Booking b : me.getBookings()) {
            if (b.getDate().isBefore(today)) {
                list.add(b);
            }
        }
        Algorithms.mergeSort(list, Algorithms.SortField.DATE, true);
        return list;
    }
}
