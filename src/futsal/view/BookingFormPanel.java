package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Court;
import futsal.model.Customer;
import futsal.util.Format;
import futsal.util.Validate;

import java.awt.Component;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

// Screens 12 and 13: add a booking, or edit one. When something is wrong the
// form shows a red banner with a count and a red message under each bad field.
public class BookingFormPanel extends Screen {

    private static final String PICK_CUSTOMER = "Select a customer";

    private Booking editing = null;
    private String[] draft = null; // typed values kept after a failed save
    private final Map<String, String> errors = new HashMap<>();

    // References kept so Cancel can check for unsaved changes.
    private JComboBox<String> customerBox;
    private JComboBox<String> courtBox;
    private JTextField dateField;
    private JTextField startField;
    private JTextField hoursField;
    private JTextField priceField;
    private JComboBox<String> statusBox;
    private JTextArea noteArea;
    private JLabel courtInfo;

    public BookingFormPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    public void setEditing(Booking booking) {
        this.editing = booking;
        this.draft = null;
        this.errors.clear();
    }

    @Override
    protected void buildUI() {
        sidebar("Bookings");

        boolean adding = editing == null;
        title(adding ? "Add a booking" : "Edit booking " + editing.getId(), 238, 76, 400);

        var content = mark();
        int dy = errors.isEmpty() ? 0 : 66;
        if (!errors.isEmpty()) {
            errorBanner(238, 132, 944, 48,
                    plural(errors.size(), "field") + " need attention. Nothing has been saved.");
        }

        card(238, 132 + dy, 944, 587);
        heading("Booking details (* required)", 259, 154 + dy, 400);

        // Customer
        bold("Customer *", 259, 190 + dy, 200);
        customerBox = combo(259, 215 + dy, 439, 44, customerItems());
        customerBox.setSelectedItem(value(0, adding ? PICK_CUSTOMER : editing.getCustomer().getName()));
        fieldError("customer", customerBox, 259, 266 + dy, 439);

        // Court
        bold("Court *", 722, 190 + dy, 200);
        courtBox = combo(722, 215 + dy, 439, 44, courtItems());
        courtBox.setSelectedItem(value(1, adding ? firstCourtName() : editing.getCourt().getName()));
        courtInfo = muted("", 722, 266 + dy, 439);

        // Date
        bold("Date *", 259, 300 + dy, 200);
        dateField = field(259, 325 + dy, 439, 44);
        dateField.setText(value(2, adding ? LocalDate.now().toString() : editing.getDate().toString()));
        if (errors.containsKey("date")) {
            markInvalid(dateField);
            error(errors.get("date"), 259, 376 + dy, 439);
        } else {
            muted("YYYY-MM-DD, today up to 30 days ahead", 259, 376 + dy, 439);
        }

        // Start time
        bold("Start time *", 722, 300 + dy, 200);
        startField = field(722, 325 + dy, 439, 44);
        startField.setText(value(3, adding ? "06:00" : Format.time(editing.getStartTime())));
        if (errors.containsKey("start")) {
            markInvalid(startField);
            error(errors.get("start"), 722, 376 + dy, 439);
        } else {
            muted("On the hour, within the court's opening hours", 722, 376 + dy, 439);
        }

        // Hours
        bold("Hours *", 259, 410 + dy, 200);
        hoursField = field(259, 434 + dy, 439, 44);
        hoursField.setText(value(4, adding ? "1" : String.valueOf(editing.getHours())));
        if (errors.containsKey("hours")) {
            markInvalid(hoursField);
            error(errors.get("hours"), 259, 485 + dy, 439);
        } else {
            muted("1 to 3", 259, 485 + dy, 439);
        }

        // Price (worked out automatically, not typed)
        bold("Price (Rs) *", 722, 410 + dy, 200);
        priceField = field(722, 434 + dy, 439, 44);
        priceField.setEditable(false);
        muted("Filled in from court and hours", 722, 485 + dy, 439);

        // Payment status
        bold("Payment status *", 259, 519 + dy, 200);
        statusBox = combo(259, 544 + dy, 439, 44,
                new String[]{Booking.UNPAID, Booking.WAITING, Booking.PAID});
        statusBox.setSelectedItem(value(6, adding ? Booking.UNPAID : editing.getPaymentStatus()));

        // Note
        bold("Note", 722, 519 + dy, 200);
        noteArea = area(722, 544 + dy, 439, 72);
        noteArea.setText(value(7, adding ? "" : editing.getNote()));
        if (errors.containsKey("note")) {
            error(errors.get("note"), 722, 623 + dy, 439);
        } else {
            muted("Optional, up to 200 characters", 722, 623 + dy, 439);
        }

        // Keep the court info line and the price in step with the choices.
        courtBox.addActionListener(e -> recompute());
        hoursField.getDocument().addDocumentListener((SimpleDocListener) e -> recompute());
        recompute();

        button("Save booking", 259, 654 + dy, 140, 44, true, e -> save());
        button("Clear", 415, 654 + dy, 81, 44, false, e -> clearForm());
        button("Cancel", 512, 654 + dy, 92, 44, false, e -> cancel());

        center(content); // keep the form centred as the window widens
    }

    // Updates the court info line and the auto-filled price.
    private void recompute() {
        Court court = app.findCourtByName((String) courtBox.getSelectedItem());
        if (court == null) {
            courtInfo.setText("");
            return;
        }
        courtInfo.setText(court.getType() + ", " + Format.rs(court.getPricePerHour()) + " an hour");
        Integer hours = Validate.parseWholeNumber(hoursField.getText().trim());
        if (hours != null && hours >= 1) {
            priceField.setText(String.valueOf(court.getPricePerHour() * hours));
        } else {
            priceField.setText("");
        }
    }

    private void save() {
        String customerName = (String) customerBox.getSelectedItem();
        String courtName = (String) courtBox.getSelectedItem();
        String dateText = dateField.getText().trim();
        String startText = startField.getText().trim();
        String hoursText = hoursField.getText().trim();
        String status = (String) statusBox.getSelectedItem();
        String note = noteArea.getText().trim();

        draft = new String[]{customerName, courtName, dateText, startText, hoursText, "", status, note};
        errors.clear();

        Customer customer = app.findCustomerByName(customerName);
        if (customer == null) {
            errors.put("customer", "Select a customer.");
        }
        Court court = app.findCourtByName(courtName);

        LocalDate date = Validate.parseDate(dateText);
        if (date == null) {
            errors.put("date", "This date does not exist. Use YYYY-MM-DD.");
        } else if (date.isBefore(LocalDate.now())) {
            errors.put("date", "Date cannot be in the past.");
        } else if (date.isAfter(LocalDate.now().plusDays(30))) {
            errors.put("date", "Date can be up to 30 days ahead.");
        }

        LocalTime start = Validate.parseTime(startText);
        Integer hours = Validate.parseWholeNumber(hoursText);
        if (hours == null || hours < 1 || hours > 3) {
            errors.put("hours", "Enter a whole number from 1 to 3.");
        }
        if (start == null) {
            errors.put("start", "Enter a time as HH:MM.");
        } else if (!Validate.isOnTheHour(start)) {
            errors.put("start", "Start time must be on the hour.");
        } else if (court != null) {
            LocalTime lastStart = court.getClosingTime().minusHours(1);
            if (start.isBefore(court.getOpeningTime()) || start.isAfter(lastStart)) {
                errors.put("start", "Time must be between " + Format.time(court.getOpeningTime())
                        + " and " + Format.time(lastStart) + ".");
            } else if (hours != null && hours >= 1
                    && start.plusHours(hours).isAfter(court.getClosingTime())) {
                errors.put("start", "The booking must end by " + Format.time(court.getClosingTime()) + ".");
            }
        }

        if (note.length() > 200) {
            errors.put("note", "Note must be 200 characters or fewer.");
        }

        if (!errors.isEmpty()) {
            onShow();
            return;
        }

        // All fields are fine; now check the courts are not double-booked.
        String exceptId = editing == null ? "" : editing.getId();
        if (app.overlaps(court, date, start, hours, exceptId)) {
            Booking clash = findClash(court, date, start, hours, exceptId);
            String when = clash == null ? "that time"
                    : Format.timeRange(clash.getStartTime(), clash.getEndTime())
                    + " on " + Format.dateLong(clash.getDate());
            Dialogs.info(this, "Time already booked",
                    court.getName() + " is booked from " + when + ". Choose another time or court.", "OK");
            return;
        }

        int price = court.getPricePerHour() * hours;
        final Customer finalCustomer = customer;
        final LocalTime finalStart = start;
        final int finalHours = hours;
        boolean saved = saveWithRetry(() -> {
            if (editing == null) {
                app.createBooking(finalCustomer, court, date, finalStart, finalHours, price, status, note);
            } else {
                app.updateBooking(editing, finalCustomer, court, date, finalStart, finalHours, price, status, note);
            }
        });
        if (!saved) {
            return;
        }

        String savedId = editing == null ? lastBookingId() : editing.getId();
        Dialogs.info(this, "Booking saved",
                "Booking " + savedId + " was saved for " + finalCustomer.getName() + ".", "OK");
        setEditing(null);
        frame.show(MainFrame.BOOKINGS);
    }

    // Finds the booking that clashes, so the message can name its time.
    private Booking findClash(Court court, LocalDate date, LocalTime start, int hours, String exceptId) {
        LocalTime end = start.plusHours(hours);
        for (Booking b : app.getBookings()) {
            if (b.getId().equals(exceptId)) {
                continue;
            }
            if (b.getCourt() == court && b.getDate().isEqual(date)
                    && start.isBefore(b.getEndTime()) && b.getStartTime().isBefore(end)) {
                return b;
            }
        }
        return null;
    }

    private void clearForm() {
        setEditing(editing); // keep add/edit mode, just clear typed values and errors
        onShow();
    }

    private void cancel() {
        if (isDirty()) {
            boolean discard = Dialogs.confirm(this, "Discard changes?",
                    "This form has changes that have not been saved.", "Keep editing", "Discard");
            if (!discard) {
                return;
            }
        }
        setEditing(null);
        frame.show(MainFrame.BOOKINGS);
    }

    // True if what is on screen differs from what we started with.
    private boolean isDirty() {
        boolean adding = editing == null;
        if (!((String) customerBox.getSelectedItem())
                .equals(adding ? PICK_CUSTOMER : editing.getCustomer().getName())) {
            return true;
        }
        if (!dateField.getText().trim().equals(adding ? LocalDate.now().toString() : editing.getDate().toString())) {
            return true;
        }
        if (!startField.getText().trim().equals(adding ? "06:00" : Format.time(editing.getStartTime()))) {
            return true;
        }
        if (!hoursField.getText().trim().equals(adding ? "1" : String.valueOf(editing.getHours()))) {
            return true;
        }
        return !noteArea.getText().trim().equals(adding ? "" : editing.getNote());
    }

    // --- Small helpers -----------------------------------------------------

    private String[] customerItems() {
        List<Customer> customers = app.getCustomers();
        String[] items = new String[customers.size() + 1];
        items[0] = PICK_CUSTOMER;
        for (int i = 0; i < customers.size(); i++) {
            items[i + 1] = customers.get(i).getName();
        }
        return items;
    }

    private String[] courtItems() {
        List<Court> courts = app.getCourts();
        String[] items = new String[courts.size()];
        for (int i = 0; i < courts.size(); i++) {
            items[i] = courts.get(i).getName();
        }
        return items;
    }

    private String firstCourtName() {
        return app.getCourts().isEmpty() ? "" : app.getCourts().get(0).getName();
    }

    private String lastBookingId() {
        List<Booking> all = app.getBookings();
        return all.isEmpty() ? "" : all.get(all.size() - 1).getId();
    }

    private void fieldError(String key, Component field, int px, int py, int w) {
        if (errors.containsKey(key)) {
            markInvalid(field);
            error(errors.get(key), px, py, w);
        }
    }

    private String value(int index, String fallback) {
        return draft != null ? draft[index] : fallback;
    }

    // A document listener where all three events do the same thing.
    private interface SimpleDocListener extends DocumentListener {
        void update(DocumentEvent e);

        @Override
        default void insertUpdate(DocumentEvent e) {
            update(e);
        }

        @Override
        default void removeUpdate(DocumentEvent e) {
            update(e);
        }

        @Override
        default void changedUpdate(DocumentEvent e) {
            update(e);
        }
    }
}
