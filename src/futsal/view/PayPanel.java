package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.util.Format;
import futsal.util.Validate;

import java.awt.Font;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

// Screen 7: a customer enters the details of a payment they have already made.
// The app only records the details; it does not take money.
public class PayPanel extends Screen {

    private Booking booking;
    private String[] draft = null; // method, amount, transaction id, date
    private final Map<String, String> errors = new HashMap<>();

    public PayPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
        this.draft = null;
        this.errors.clear();
    }

    @Override
    protected void buildUI() {
        sidebar("Pay");

        if (booking == null) {
            title("Pay for booking", 238, 76, 300);
            muted("Open a booking from My bookings to pay for it.", 238, 140, 400);
            return;
        }

        title("Pay for booking " + booking.getId(), 238, 76, 400);

        var content = mark();
        int dy = errors.isEmpty() ? 0 : 66;
        if (!errors.isEmpty()) {
            errorBanner(238, 132, 944, 48,
                    plural(errors.size(), "field") + " need attention. Nothing has been sent.");
        }

        buildForm(dy);
        buildSummary(dy);
        center(content); // keep the two cards centred as the window widens
    }

    private void buildForm(int dy) {
        card(238, 132 + dy, 572, 391);
        heading("Payment details (* required)", 259, 154 + dy, 300);
        muted("Pay the futsal centre first, then enter the details here.", 259, 190 + dy, 400);

        bold("Payment method *", 259, 224 + dy, 200);
        JComboBox<String> method = combo(259, 248 + dy, 253, 44,
                new String[]{"eSewa", "Khalti", "Bank transfer", "Cash"});
        method.setSelectedItem(value(0, "eSewa"));

        bold("Amount paid (Rs) *", 536, 224 + dy, 200);
        JTextField amount = field(536, 248 + dy, 253, 44);
        amount.setText(value(1, String.valueOf(booking.getPrice())));
        if (errors.containsKey("amount")) {
            markInvalid(amount);
            error(errors.get("amount"), 536, 299 + dy, 253);
        } else {
            muted("Must equal the price, " + Format.rs(booking.getPrice()), 536, 299 + dy, 253);
        }

        bold("Transaction ID *", 259, 333 + dy, 200);
        JTextField txn = field(259, 358 + dy, 253, 44);
        txn.setText(value(2, ""));
        if (errors.containsKey("txn")) {
            markInvalid(txn);
            error(errors.get("txn"), 259, 409 + dy, 253);
        } else {
            muted("From your payment receipt", 259, 409 + dy, 253);
        }

        bold("Payment date *", 536, 333 + dy, 200);
        JTextField date = field(536, 358 + dy, 253, 44);
        date.setText(value(3, LocalDate.now().toString()));
        if (errors.containsKey("date")) {
            markInvalid(date);
            error(errors.get("date"), 536, 409 + dy, 253);
        } else {
            muted("YYYY-MM-DD, not in the future", 536, 409 + dy, 253);
        }

        button("Send for confirmation", 259, 458 + dy, 200, 44, true,
                e -> send(method, amount, txn, date));
        button("Cancel", 475, 458 + dy, 92, 44, false, e -> frame.show(MainFrame.MY_BOOKINGS));
    }

    private void buildSummary(int dy) {
        card(827, 132 + dy, 355, 391);
        heading("Booking summary", 848, 154 + dy, 200);

        summaryRow("Booking", booking.getId(), 201 + dy);
        summaryRow("Court", booking.getCourt().getName(), 242 + dy);
        summaryRow("Date", Format.dateMed(booking.getDate()), 282 + dy);
        summaryRow("Time", Format.timeRange(booking.getStartTime(), booking.getEndTime()), 323 + dy);
        summaryRow("To pay", Format.rs(booking.getPrice()), 363 + dy);
    }

    private void summaryRow(String labelText, String value, int py) {
        divider(848, py - 6, 313);
        bold(labelText, 848, py, 150);
        label(value, 848, py, 313, 17, Font.PLAIN, 14, Theme.GREY_TEXT, SwingConstants.RIGHT);
    }

    private void send(JComboBox<String> method, JTextField amount, JTextField txn, JTextField date) {
        String methodValue = (String) method.getSelectedItem();
        String amountText = amount.getText().trim();
        String txnText = txn.getText().trim();
        String dateText = date.getText().trim();

        draft = new String[]{methodValue, amountText, txnText, dateText};
        errors.clear();

        Integer amountValue = Validate.parseWholeNumber(amountText);
        if (amountValue == null) {
            errors.put("amount", "Enter the amount as a number.");
        } else if (amountValue != booking.getPrice()) {
            errors.put("amount", "Amount must equal the price, " + Format.rs(booking.getPrice()) + ".");
        }

        if (Validate.isEmpty(txnText)) {
            errors.put("txn", "Enter the transaction ID from your receipt.");
        }

        LocalDate paymentDate = Validate.parseDate(dateText);
        if (paymentDate == null) {
            errors.put("date", "Enter the date as YYYY-MM-DD.");
        } else if (paymentDate.isAfter(LocalDate.now())) {
            errors.put("date", "Payment date cannot be in the future.");
        }

        if (!errors.isEmpty()) {
            onShow();
            return;
        }

        final int finalAmount = amountValue;
        final LocalDate finalDate = paymentDate;
        boolean sent = saveWithRetry(() ->
                app.sendPayment(booking, methodValue, finalAmount, txnText, finalDate));
        if (!sent) {
            return;
        }
        Dialogs.info(this, "Payment sent",
                "Your payment details were sent. The centre will confirm them soon.", "OK");
        setBooking(null);
        frame.show(MainFrame.MY_BOOKINGS);
    }

    private String value(int index, String fallback) {
        return draft != null ? draft[index] : fallback;
    }
}
