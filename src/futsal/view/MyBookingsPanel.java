package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Customer;
import futsal.util.Algorithms;
import futsal.util.Format;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Screen 6: the customer's own bookings, split into coming up and played.
public class MyBookingsPanel extends Screen {

    public MyBookingsPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("My bookings");
        title("My bookings", 238, 76, 200);
        var topBtn = mark();
        button("Book a court", 1049, 70, 133, 44, true, e -> frame.show(MainFrame.BOOK));
        right(topBtn);

        Customer me = app.getCurrentCustomer();
        if (me == null) {
            return;
        }

        ArrayList<Booking> upcoming = splitByDate(me, true);
        ArrayList<Booking> played = splitByDate(me, false);

        // Coming up
        heading("Coming up", 238, 133, 200);
        int comingHeight = 42 + Math.max(1, upcoming.size()) * 47;
        TablePanel coming = table(238, 172, 944, comingHeight);
        setBookingColumns(coming);
        coming.setEmptyMessage("No bookings coming up.");
        List<TablePanel.Row> comingRows = new ArrayList<>();
        for (Booking b : upcoming) {
            List<TablePanel.Action> actions = new ArrayList<>();
            if (Booking.UNPAID.equals(b.getPaymentStatus())) {
                actions.add(new TablePanel.Action("Pay", () -> frame.openPay(b)));
            }
            actions.add(new TablePanel.Action("Cancel", () -> cancel(b)));
            comingRows.add(bookingRow(b, actions));
        }
        coming.setRows(comingRows);
        stretchWidth(coming);

        // Played
        int playedHeadingY = 172 + comingHeight + 20;
        heading("Played", 238, playedHeadingY, 200);
        int playedTableY = playedHeadingY + 39;
        int playedHeight = 42 + Math.max(1, played.size()) * 47;
        TablePanel playedTable = table(238, playedTableY, 944, playedHeight);
        setBookingColumns(playedTable);
        playedTable.setEmptyMessage("No games played yet.");
        List<TablePanel.Row> playedRows = new ArrayList<>();
        for (Booking b : played) {
            List<TablePanel.Action> actions = new ArrayList<>();
            actions.add(new TablePanel.Action("Book again", () -> frame.show(MainFrame.BOOK)));
            playedRows.add(bookingRow(b, actions));
        }
        playedTable.setRows(playedRows);
        stretchWidth(playedTable);
    }

    private void setBookingColumns(TablePanel t) {
        t.setColumns(new TablePanel.Column[]{
                new TablePanel.Column("ID", 13, false, false),
                new TablePanel.Column("Court", 108, false, true),
                new TablePanel.Column("Date", 258, false, false),
                new TablePanel.Column("Time", 409, false, false),
                new TablePanel.Column("Price", 686, true, false),
                new TablePanel.Column("Payment", 710, false, false),
                new TablePanel.Column("Actions", 823, false, false)
        });
        t.setActionsX(829);
    }

    private TablePanel.Row bookingRow(Booking b, List<TablePanel.Action> actions) {
        return new TablePanel.Row(new String[]{
                b.getId(), b.getCourt().getName(), b.getDate().toString(),
                Format.timeRange(b.getStartTime(), b.getEndTime()),
                Format.rs(b.getPrice()), b.getPaymentStatus(), null
        }, actions);
    }

    private void cancel(Booking b) {
        boolean yes = Dialogs.confirm(this, "Cancel booking?",
                "Cancel booking " + b.getId() + "? This frees the time slot.",
                "Keep booking", "Cancel booking");
        if (yes && saveWithRetry(() -> app.deleteBooking(b))) {
            onShow();
        }
    }

    // Upcoming (today or later, earliest first) or played (past, latest first).
    private ArrayList<Booking> splitByDate(Customer me, boolean upcoming) {
        ArrayList<Booking> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Booking b : me.getBookings()) {
            boolean isUpcoming = !b.getDate().isBefore(today);
            if (isUpcoming == upcoming) {
                list.add(b);
            }
        }
        Algorithms.mergeSort(list, Algorithms.SortField.DATE, !upcoming);
        return list;
    }
}
