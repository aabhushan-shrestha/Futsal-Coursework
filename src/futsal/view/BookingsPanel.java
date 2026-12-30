package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Court;
import futsal.util.Algorithms;
import futsal.util.Format;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JTextField;

// Screen 11: the admin sees every booking, can find and filter them, and can
// edit, delete or undo a delete.
public class BookingsPanel extends Screen {

    private String filterText = "";       // typed customer name to find
    private String filterCourt = "All courts";

    public BookingsPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("Bookings");
        title("Bookings", 238, 76, 200);

        var topButtons = mark();
        button("Undo delete", 894, 70, 130, 44, false, e -> undo());
        button("Add a booking", 1036, 70, 146, 44, true, e -> frame.openBookingForm(null));
        right(topButtons);

        bold("Find a customer", 238, 133, 200);
        JTextField find = field(238, 158, 399, 44);
        find.setText(filterText);

        bold("Court", 649, 133, 200);
        String[] courtItems = courtItems();
        JComboBox<String> courtBox = combo(649, 158, 239, 44, courtItems);
        courtBox.setSelectedItem(filterCourt);

        button("Find", 900, 158, 73, 44, false, e -> {
            filterText = find.getText().trim();
            filterCourt = (String) courtBox.getSelectedItem();
            onShow();
        });
        button("More search and sort", 986, 158, 196, 44, false,
                e -> frame.show(MainFrame.SEARCH_SORT));

        // Work out which bookings to show.
        List<Booking> shown = filtered();

        int height = 42 + Math.max(1, shown.size()) * 47;
        TablePanel t = table(238, 220, 944, height);
        t.setColumns(new TablePanel.Column[]{
                new TablePanel.Column("ID", 13, false, false),
                new TablePanel.Column("Customer", 79, false, true),
                new TablePanel.Column("Court", 263, false, false),
                new TablePanel.Column("Date", 364, false, false),
                new TablePanel.Column("Time", 486, false, false),
                new TablePanel.Column("Price", 713, true, false),
                new TablePanel.Column("Payment", 737, false, false),
                new TablePanel.Column("Actions", 830, false, false)
        });
        t.setActionsX(836);
        t.setEmptyMessage("No bookings to show.");

        List<TablePanel.Row> rows = new ArrayList<>();
        for (Booking b : shown) {
            List<TablePanel.Action> actions = new ArrayList<>();
            actions.add(new TablePanel.Action("Edit", () -> frame.openBookingForm(b)));
            actions.add(new TablePanel.Action("Delete", () -> deleteBooking(b)));
            rows.add(new TablePanel.Row(new String[]{
                    b.getId(), b.getCustomer().getName(), b.getCourt().getName(),
                    b.getDate().toString(), Format.timeRange(b.getStartTime(), b.getEndTime()),
                    Format.rs(b.getPrice()), b.getPaymentStatus(), null
            }, actions));
        }
        t.setRows(rows);
        stretchWidth(t); // the table fills the window width

        muted("Showing " + shown.size() + " of " + app.getBookings().size() + " bookings",
                238, 240 + height + 19, 400);
    }

    // Applies the find text (partial, linear search) and the court filter.
    private List<Booking> filtered() {
        ArrayList<Booking> list;
        if (filterText.isEmpty()) {
            list = new ArrayList<>(app.getBookings());
        } else {
            list = Algorithms.linearSearchByName(app.getBookings(), filterText);
        }
        if (!"All courts".equals(filterCourt)) {
            ArrayList<Booking> byCourt = new ArrayList<>();
            for (Booking b : list) {
                if (b.getCourt().getName().equals(filterCourt)) {
                    byCourt.add(b);
                }
            }
            list = byCourt;
        }
        return list;
    }

    private String[] courtItems() {
        List<Court> courts = app.getCourts();
        String[] items = new String[courts.size() + 1];
        items[0] = "All courts";
        for (int i = 0; i < courts.size(); i++) {
            items[i + 1] = courts.get(i).getName();
        }
        return items;
    }

    private void deleteBooking(Booking b) {
        boolean yes = Dialogs.confirm(this, "Delete booking?",
                "Delete booking " + b.getId() + " for " + b.getCustomer().getName()
                        + "? You can restore it with Undo delete until you close the app.",
                "Keep booking", "Delete booking");
        if (yes && saveWithRetry(() -> app.deleteBooking(b))) {
            onShow();
        }
    }

    private void undo() {
        if (!app.canUndo()) {
            Dialogs.info(this, "Nothing to undo",
                    "There are no deleted bookings to restore.", "OK");
            return;
        }
        if (saveWithRetry(() -> app.undoDelete())) {
            onShow();
        }
    }
}
