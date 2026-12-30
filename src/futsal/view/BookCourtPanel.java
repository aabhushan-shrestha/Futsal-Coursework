package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Court;
import futsal.model.Customer;
import futsal.util.Format;
import futsal.util.Validate;

import java.awt.Font;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

// Screen 5: a customer picks a court, date, time and hours, sees a live
// summary, and confirms. Times already taken are shown as booked.
public class BookCourtPanel extends Screen {

    private final int[] columnX = {259, 377, 494, 612, 730};

    // The current choices on the screen.
    private String courtName;
    private String dateText;
    private LocalTime selectedStart;
    private int hours;

    public BookCourtPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    public void onShow() {
        // Start fresh each time the customer opens the screen.
        courtName = app.getCourts().isEmpty() ? "" : app.getCourts().get(0).getName();
        dateText = LocalDate.now().toString();
        selectedStart = null;
        hours = 1;
        rebuild();
    }

    @Override
    protected void buildUI() {
        sidebar("Book a court");
        title("Book a court", 238, 76, 200);

        Court court = currentCourt();
        var content = mark();
        buildChooser(court);
        buildSummary(court);
        center(content); // keep the two cards centred as the window widens
    }

    private void buildChooser(Court court) {
        card(238, 132, 620, 479);
        heading("Choose a court and time (* required)", 259, 154, 400);

        bold("Court *", 259, 190, 200);
        JComboBox<String> courtBox = combo(259, 215, 277, 44, courtItems());
        courtBox.setSelectedItem(courtName);
        courtBox.addActionListener(e -> {
            courtName = (String) courtBox.getSelectedItem();
            selectedStart = null; // the old time may not apply to the new court
            rebuild();
        });
        if (court != null) {
            muted(court.getType() + ", " + Format.rs(court.getPricePerHour()) + " an hour", 259, 266, 277);
        }

        bold("Date *", 560, 190, 200);
        JTextField date = field(560, 215, 277, 44);
        date.setText(dateText);
        date.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                if (!date.getText().trim().equals(dateText)) {
                    dateText = date.getText().trim();
                    selectedStart = null;
                    rebuild();
                }
            }
        });
        muted("YYYY-MM-DD, today or up to 30 days ahead", 560, 266, 300);

        bold("Start time *", 259, 298, 200);
        buildSlots(court);

        bold("Hours *", 259, 498, 200);
        JComboBox<String> hoursBox = combo(259, 522, 277, 44, new String[]{"1", "2", "3"});
        hoursBox.setSelectedItem(String.valueOf(hours));
        hoursBox.addActionListener(e -> {
            hours = Integer.parseInt((String) hoursBox.getSelectedItem());
            rebuild();
        });
        if (court != null) {
            muted("The court closes at " + Format.time(court.getClosingTime()), 259, 573, 277);
        }

        bold("Note", 560, 498, 200);
        field(560, 522, 277, 44); // optional, read at confirm time from this field
        muted("Optional, up to 200 characters", 560, 573, 277);
    }

    // The grid of hourly time-slot buttons.
    private void buildSlots(Court court) {
        if (court == null) {
            return;
        }
        LocalDate date = Validate.parseDate(dateText);
        ArrayList<LocalTime> booked = bookedTimes(court, date);

        int i = 0;
        LocalTime last = court.getClosingTime().minusHours(1);
        for (LocalTime t = court.getOpeningTime(); !t.isAfter(last); t = t.plusHours(1)) {
            int x = columnX[i % 5];
            int y = 331 + (i / 5) * 54;
            boolean isBooked = booked.contains(t);
            boolean isSelected = t.equals(selectedStart);
            slotButton(t, x, y, isBooked, isSelected);
            i++;
        }
    }

    private void slotButton(LocalTime time, int px, int py, boolean booked, boolean selected) {
        RoundedButton b = new RoundedButton(booked ? Format.time(time) + " booked" : Format.time(time));
        if (booked) {
            b.setBackground(Theme.DIVIDER);
            b.setForeground(Theme.GREY_TEXT);
            b.setEnabled(false);
        } else if (selected) {
            b.setBackground(Theme.DARK);
            b.setForeground(Theme.WHITE);
        } else {
            b.setBackground(Theme.WHITE);
            b.setForeground(Theme.DARK);
        }
        b.setFont(Theme.arialFont(Font.BOLD, sf(14)));
        b.setBounds(rx(px), ry(py), sv(108), sv(44));
        if (!booked) {
            b.addActionListener(e -> {
                selectedStart = time;
                rebuild();
            });
        }
        front(b);
    }

    private void buildSummary(Court court) {
        card(874, 132, 308, 479);
        heading("Your booking", 895, 154, 200);

        int total = court == null ? 0 : court.getPricePerHour() * hours;
        LocalDate date = Validate.parseDate(dateText);

        summaryRow("Court", court == null ? "—" : court.getName(), 201);
        summaryRow("Date", date == null ? dateText : Format.dateMed(date), 242);
        String time = selectedStart == null ? "—"
                : Format.timeRange(selectedStart, selectedStart.plusHours(hours));
        summaryRow("Time", time, 283);
        summaryRow("Hours", String.valueOf(hours), 323);
        summaryRow("Total", Format.rs(total), 364);

        button("Confirm booking", 895, 406, 266, 44, true, e -> confirm());
        button("Cancel", 895, 464, 266, 44, false, e -> frame.show(MainFrame.CUST_DASHBOARD));
    }

    private void summaryRow(String labelText, String value, int py) {
        divider(895, py - 6, 266);
        bold(labelText, 895, py, 120);
        label(value, 895, py, 266, 17, Font.PLAIN, 14, Theme.GREY_TEXT, SwingConstants.RIGHT);
    }

    private void confirm() {
        Customer me = app.getCurrentCustomer();
        Court court = currentCourt();
        if (me == null || court == null) {
            return;
        }
        LocalDate date = Validate.parseDate(dateText);
        if (date == null) {
            Dialogs.info(this, "Check the date", "Enter a real date as YYYY-MM-DD.", "OK");
            return;
        }
        if (date.isBefore(LocalDate.now()) || date.isAfter(LocalDate.now().plusDays(30))) {
            Dialogs.info(this, "Check the date",
                    "Pick a date from today up to 30 days ahead.", "OK");
            return;
        }
        if (selectedStart == null) {
            Dialogs.info(this, "Pick a time", "Choose a start time for your booking.", "OK");
            return;
        }
        if (selectedStart.plusHours(hours).isAfter(court.getClosingTime())) {
            Dialogs.info(this, "Too late in the day",
                    "The booking must end by " + Format.time(court.getClosingTime())
                            + ". Choose fewer hours or an earlier time.", "OK");
            return;
        }
        if (app.overlaps(court, date, selectedStart, hours, "")) {
            Dialogs.info(this, "Time already booked",
                    court.getName() + " is booked around " + Format.time(selectedStart)
                            + " on " + Format.dateLong(date) + ". Choose another time or court.", "OK");
            return;
        }

        int price = court.getPricePerHour() * hours;
        boolean saved = saveWithRetry(() ->
                app.createBooking(me, court, date, selectedStart, hours, price, Booking.UNPAID, ""));
        if (!saved) {
            return;
        }
        Dialogs.info(this, "Booking saved",
                "Your booking is saved. Pay for it to confirm your game.", "OK");
        frame.show(MainFrame.MY_BOOKINGS);
    }

    // The times that are already taken on this court and date.
    private ArrayList<LocalTime> bookedTimes(Court court, LocalDate date) {
        ArrayList<LocalTime> taken = new ArrayList<>();
        if (date == null) {
            return taken;
        }
        for (Booking b : app.getBookings()) {
            if (b.getCourt() == court && b.getDate().isEqual(date)) {
                for (LocalTime t = b.getStartTime(); t.isBefore(b.getEndTime()); t = t.plusHours(1)) {
                    taken.add(t);
                }
            }
        }
        return taken;
    }

    private Court currentCourt() {
        Court court = app.findCourtByName(courtName);
        if (court == null && !app.getCourts().isEmpty()) {
            court = app.getCourts().get(0);
        }
        return court;
    }

    private String[] courtItems() {
        ArrayList<Court> courts = app.getCourts();
        String[] items = new String[courts.size()];
        for (int i = 0; i < courts.size(); i++) {
            items[i] = courts.get(i).getName();
        }
        return items;
    }
}
