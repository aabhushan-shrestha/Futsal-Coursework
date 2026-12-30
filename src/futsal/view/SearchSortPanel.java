package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.util.Algorithms;
import futsal.util.Format;
import futsal.util.Validate;

import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

// Screen 14: search bookings (by partial text with linear search, or by exact
// name or date with binary search) and sort them with merge sort.
public class SearchSortPanel extends Screen {

    // Remembered search settings, so the results stay after a rebuild.
    private String nameText = "";
    private String noteText = "";
    private String fromText = "";
    private String toText = "";
    private boolean exact = false;       // false = contains, true = exact
    private boolean sortByPrice = true;  // false = sort by date
    private boolean highestFirst = true;
    private boolean applied = false;

    public SearchSortPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        sidebar("Search and sort");
        title("Search and sort bookings", 238, 76, 400);

        // The Search and Sort cards sit at the left and right of the window.
        beginRow();
        var searchMark = mark();
        buildSearchCard();
        item(searchMark);
        var sortMark = mark();
        buildSortCard();
        item(sortMark);
        endRow();

        buildResults();
    }

    private void buildSearchCard() {
        card(238, 132, 548, 315);
        heading("Search", 259, 154, 200);

        bold("Customer name", 259, 190, 200);
        JTextField name = field(259, 215, 241, 44);
        name.setText(nameText);

        bold("Note", 524, 190, 200);
        JTextField note = field(524, 215, 241, 44);
        note.setText(noteText);

        bold("Date from", 259, 276, 200);
        JTextField from = field(259, 301, 197, 44);
        from.setText(fromText);
        datePicker(from, 460, 301);

        bold("Date to", 524, 276, 200);
        JTextField to = field(524, 301, 197, 44);
        to.setText(toText);
        datePicker(to, 725, 301);

        bold("Match", 259, 360, 200);
        JRadioButton contains = radio("Contains the text", 259, 393, 170, !exact);
        JRadioButton exactMatch = radio("Exact name or date", 418, 393, 180, exact);
        ButtonGroup matchGroup = new ButtonGroup();
        matchGroup.add(contains);
        matchGroup.add(exactMatch);

        // Stash the live fields so the Apply button (built later) can read them.
        this.searchName = name;
        this.searchNote = note;
        this.searchFrom = from;
        this.searchTo = to;
        this.searchExact = exactMatch;
    }

    // Live references used by the Apply button.
    private JTextField searchName;
    private JTextField searchNote;
    private JTextField searchFrom;
    private JTextField searchTo;
    private JRadioButton searchExact;

    private void buildSortCard() {
        card(803, 132, 379, 315);
        heading("Sort", 824, 154, 200);

        bold("Sort by", 824, 190, 200);
        JComboBox<String> sortBy = combo(824, 215, 337, 44, new String[]{"Price", "Date"});
        sortBy.setSelectedItem(sortByPrice ? "Price" : "Date");

        bold("Order", 824, 274, 200);
        JRadioButton highest = radio("Highest first", 824, 308, 110, highestFirst);
        JRadioButton lowest = radio("Lowest first", 950, 308, 110, !highestFirst);
        ButtonGroup orderGroup = new ButtonGroup();
        orderGroup.add(highest);
        orderGroup.add(lowest);

        button("Apply", 824, 355, 85, 44, true, e -> {
            nameText = searchName.getText().trim();
            noteText = searchNote.getText().trim();
            fromText = searchFrom.getText().trim();
            toText = searchTo.getText().trim();
            exact = searchExact.isSelected();
            sortByPrice = "Price".equals(sortBy.getSelectedItem());
            highestFirst = highest.isSelected();
            applied = true;
            onShow();
        });
        button("Reset", 924, 355, 83, 44, false, e -> {
            nameText = "";
            noteText = "";
            fromText = "";
            toText = "";
            exact = false;
            sortByPrice = true;
            highestFirst = true;
            applied = false;
            onShow();
        });

    }

    private void buildResults() {
        List<Booking> results = applied ? runSearch() : new ArrayList<>();
        if (applied) {
            label(plural(results.size(), "booking") + " found", 238, 466, 300, 19,
                    Font.BOLD, 15, Theme.DARK, javax.swing.SwingConstants.LEFT);
        } else {
            label("Set your search, then press Apply.", 238, 466, 400, 19,
                    Font.BOLD, 15, Theme.GREY_TEXT, javax.swing.SwingConstants.LEFT);
        }

        int height = 42 + Math.max(1, results.size()) * 47;
        TablePanel t = table(238, 504, 944, height);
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
        t.setEmptyMessage(applied ? "No bookings match your search." : "No results yet.");

        List<TablePanel.Row> rows = new ArrayList<>();
        for (Booking b : results) {
            List<TablePanel.Action> actions = new ArrayList<>();
            actions.add(new TablePanel.Action("Edit", () -> frame.openBookingForm(b)));
            rows.add(new TablePanel.Row(new String[]{
                    b.getId(), b.getCustomer().getName(), b.getCourt().getName(),
                    b.getDate().toString(), Format.timeRange(b.getStartTime(), b.getEndTime()),
                    Format.rs(b.getPrice()), b.getPaymentStatus(), null
            }, actions));
        }
        t.setRows(rows);
        stretchWidth(t);
    }

    // Runs the search, then sorts the results.
    private List<Booking> runSearch() {
        ArrayList<Booking> results;

        if (exact) {
            // Binary search on a sorted copy, for an exact name or exact date.
            if (!nameText.isEmpty()) {
                ArrayList<Booking> byName = new ArrayList<>(app.getBookings());
                Algorithms.mergeSort(byName, Algorithms.SortField.NAME, false);
                results = Algorithms.binarySearchByName(byName, nameText);
            } else if (Validate.parseDate(fromText) != null) {
                ArrayList<Booking> byDate = new ArrayList<>(app.getBookings());
                Algorithms.mergeSort(byDate, Algorithms.SortField.DATE, false);
                results = Algorithms.binarySearchByDate(byDate, Validate.parseDate(fromText));
            } else {
                results = new ArrayList<>();
            }
        } else {
            // Partial match with a linear search, then extra filters.
            if (!nameText.isEmpty()) {
                results = Algorithms.linearSearchByName(app.getBookings(), nameText);
            } else {
                results = new ArrayList<>(app.getBookings());
            }
            if (!noteText.isEmpty()) {
                results = keepNoteContains(results, noteText);
            }
            LocalDate from = Validate.parseDate(fromText);
            LocalDate to = Validate.parseDate(toText);
            if (from != null) {
                results = keepFrom(results, from);
            }
            if (to != null) {
                results = keepTo(results, to);
            }
        }

        // Sort the results with merge sort.
        Algorithms.mergeSort(results,
                sortByPrice ? Algorithms.SortField.PRICE : Algorithms.SortField.DATE, highestFirst);
        return results;
    }

    private ArrayList<Booking> keepNoteContains(ArrayList<Booking> list, String text) {
        String needle = text.toLowerCase();
        ArrayList<Booking> kept = new ArrayList<>();
        for (Booking b : list) {
            if (b.getNote() != null && b.getNote().toLowerCase().contains(needle)) {
                kept.add(b);
            }
        }
        return kept;
    }

    private ArrayList<Booking> keepFrom(ArrayList<Booking> list, LocalDate from) {
        ArrayList<Booking> kept = new ArrayList<>();
        for (Booking b : list) {
            if (!b.getDate().isBefore(from)) {
                kept.add(b);
            }
        }
        return kept;
    }

    private ArrayList<Booking> keepTo(ArrayList<Booking> list, LocalDate to) {
        ArrayList<Booking> kept = new ArrayList<>();
        for (Booking b : list) {
            if (!b.getDate().isAfter(to)) {
                kept.add(b);
            }
        }
        return kept;
    }

    // Adds a small calendar button next to a date field. Clicking it opens a
    // month picker; choosing a day fills the field in as YYYY-MM-DD.
    private void datePicker(JTextField field, int px, int py) {
        CalendarButton btn = new CalendarButton();
        btn.setBounds(rx(px), ry(py), sv(36), sv(44));
        CalendarPopup picker = new CalendarPopup(field);
        btn.addActionListener(e -> picker.showUnder(btn));
        front(btn);
    }

    // A styled radio button placed at a wireframe position.
    private JRadioButton radio(String text, int px, int py, int w, boolean selected) {
        JRadioButton rb = new JRadioButton(text, selected);
        rb.setFont(Theme.arialFont(Font.PLAIN, sf(14)));
        rb.setForeground(Theme.DARK);
        rb.setOpaque(false);
        rb.setBounds(rx(px), ry(py), sv(w), sv(22));
        front(rb);
        return rb;
    }
}
