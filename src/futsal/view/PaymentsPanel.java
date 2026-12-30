package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Payment;
import futsal.util.Format;

import java.util.ArrayList;
import java.util.List;

// Screen 10: the admin confirms or rejects payments that customers have sent.
public class PaymentsPanel extends Screen {

    public PaymentsPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("Payments");
        title("Payments", 238, 76, 200);

        var topBtn = mark();
        button("Confirm next in line", 999, 70, 183, 44, true, e -> confirmNext());
        right(topBtn);

        // Three summary cards, worked out from the records.
        beginRow();
        var s1 = mark();
        statCard(238, 132, 304, 115, "Waiting for confirmation",
                String.valueOf(app.countByStatus(Booking.WAITING)),
                Format.rs(app.sumByStatus(Booking.WAITING)));
        item(s1);
        var s2 = mark();
        statCard(558, 132, 304, 115, "Confirmed",
                Format.rs(app.sumByStatus(Booking.PAID)),
                plural(app.countByStatus(Booking.PAID), "booking"));
        item(s2);
        var s3 = mark();
        statCard(878, 132, 304, 115, "Not yet paid",
                Format.rs(app.sumByStatus(Booking.UNPAID)),
                plural(app.countByStatus(Booking.UNPAID), "booking"));
        item(s3);
        endGrid();

        heading("Waiting, oldest first", 238, 266, 300);

        List<Booking> waiting = app.getWaitingBookings();
        int height = 42 + Math.max(1, waiting.size()) * 47;
        TablePanel t = table(238, 305, 944, height);
        t.setColumns(new TablePanel.Column[]{
                new TablePanel.Column("Place", 13, false, false),
                new TablePanel.Column("Customer", 82, false, true),
                new TablePanel.Column("Booking", 251, false, false),
                new TablePanel.Column("Method", 343, false, false),
                new TablePanel.Column("Transaction ID", 468, false, false),
                new TablePanel.Column("Sent", 592, false, false),
                new TablePanel.Column("Amount", 778, true, false),
                new TablePanel.Column("Actions", 802, false, false)
        });
        t.setActionsX(808);
        t.setEmptyMessage("No payments waiting.");

        List<TablePanel.Row> rows = new ArrayList<>();
        int place = 1;
        for (Booking b : waiting) {
            Payment p = app.findPaymentByBooking(b.getId());
            String method = p == null ? "" : p.getMethod();
            String txn = p == null ? "" : p.getTransactionId();
            String sent = p == null ? "" : p.getDateSent().toString();
            String amount = p == null ? Format.rs(b.getPrice()) : Format.rs(p.getAmount());

            List<TablePanel.Action> actions = new ArrayList<>();
            actions.add(new TablePanel.Action("Confirm",
                    () -> { if (saveWithRetry(() -> app.confirmPayment(b))) onShow(); }));
            actions.add(new TablePanel.Action("Reject",
                    () -> { if (saveWithRetry(() -> app.rejectPayment(b))) onShow(); }));

            rows.add(new TablePanel.Row(new String[]{
                    String.valueOf(place), b.getCustomer().getName(), b.getId(),
                    method, txn, sent, amount, null
            }, actions));
            place++;
        }
        t.setRows(rows);
        stretchWidth(t);
    }

    private void confirmNext() {
        if (app.getWaitingBookings().isEmpty()) {
            Dialogs.info(this, "Nothing waiting",
                    "There are no payments waiting for confirmation.", "OK");
            return;
        }
        if (saveWithRetry(() -> app.confirmNextInLine())) {
            onShow();
        }
    }
}
