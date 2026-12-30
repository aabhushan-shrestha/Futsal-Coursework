package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Customer;
import futsal.util.Format;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JTextField;

// Screen 15: the admin sees all customers, can find them, edit or delete.
public class CustomersPanel extends Screen {

    private String filterText = "";

    public CustomersPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("Customers");
        title("Customers", 238, 76, 200);

        var addBtn = mark();
        button("Add a customer", 1026, 70, 156, 44, true, e -> frame.openCustomerForm(null));
        right(addBtn);

        bold("Find a customer", 238, 133, 200);
        JTextField find = field(238, 158, 858, 44);
        find.setText(filterText);
        button("Find", 1109, 158, 73, 44, false, e -> {
            filterText = find.getText().trim();
            onShow();
        });

        List<Customer> shown = filtered();
        int height = 42 + Math.max(1, shown.size()) * 47;

        TablePanel t = table(238, 220, 944, height);
        t.setColumns(new TablePanel.Column[]{
                new TablePanel.Column("ID", 13, false, false),
                new TablePanel.Column("Customer", 108, false, true),
                new TablePanel.Column("Phone", 343, false, false),
                new TablePanel.Column("Bookings", 610, true, false),
                new TablePanel.Column("Total booked", 780, true, false),
                new TablePanel.Column("Actions", 804, false, false)
        });
        t.setActionsX(810);
        t.setEmptyMessage("No customers yet.");

        List<TablePanel.Row> rows = new ArrayList<>();
        for (Customer c : shown) {
            int count = c.getBookings().size();
            int totalBooked = 0;
            for (Booking b : c.getBookings()) {
                totalBooked += b.getPrice();
            }
            List<TablePanel.Action> actions = new ArrayList<>();
            actions.add(new TablePanel.Action("Edit", () -> frame.openCustomerForm(c)));
            actions.add(new TablePanel.Action("Delete", () -> deleteCustomer(c, count)));
            rows.add(new TablePanel.Row(new String[]{
                    c.getId(), c.getName(), c.getPhone(),
                    String.valueOf(count), Format.rs(totalBooked), null
            }, actions));
        }
        t.setRows(rows);
        stretchWidth(t);

        muted("Showing " + shown.size() + " of " + app.getCustomers().size() + " customers",
                238, 240 + height + 19, 400);
    }

    // A simple partial (linear) search over name, username, phone and id.
    private List<Customer> filtered() {
        if (filterText.isEmpty()) {
            return new ArrayList<>(app.getCustomers());
        }
        String needle = filterText.toLowerCase();
        List<Customer> found = new ArrayList<>();
        for (Customer c : app.getCustomers()) {
            if (c.getName().toLowerCase().contains(needle)
                    || c.getUsername().toLowerCase().contains(needle)
                    || c.getPhone().contains(needle)
                    || c.getId().toLowerCase().contains(needle)) {
                found.add(c);
            }
        }
        return found;
    }

    private void deleteCustomer(Customer c, int count) {
        if (count > 0) {
            Dialogs.info(this, "Customer has bookings",
                    c.getName() + " has " + plural(count, "booking")
                            + ", so they cannot be deleted. Remove the bookings first.", "OK");
            return;
        }
        boolean yes = Dialogs.confirm(this, "Delete customer?",
                "Delete " + c.getName() + "? This cannot be undone.", "Keep customer", "Delete customer");
        if (yes && saveWithRetry(() -> app.deleteCustomer(c))) {
            onShow();
        }
    }
}
