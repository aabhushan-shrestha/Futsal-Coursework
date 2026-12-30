package futsal.view;

import futsal.controller.AppController;
import futsal.model.Court;
import futsal.util.Format;
import futsal.util.Validate;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

// Screen 9: the admin manages courts. A table on the left, an add/edit form
// on the right. The form shows its errors in red under each field.
public class CourtsPanel extends Screen {

    private Court editing = null;                 // null means we are adding
    private String[] draft = null;                // typed values kept after a failed save
    private final Map<String, String> errors = new HashMap<>();

    public CourtsPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    // Called by MainFrame when the admin clicks Edit from elsewhere.
    public void setEditing(Court court) {
        this.editing = court;
        this.draft = null;
        this.errors.clear();
    }

    @Override
    protected void buildUI() {
        sidebar("Courts");
        title("Courts", 238, 76, 200);
        buildTable();
        var formGroup = mark();
        buildForm();
        right(formGroup); // the add/edit form stays at the right edge
    }

    private void buildTable() {
        // The table grows with the number of courts so a newly added court is
        // always visible (header band + one row height per court).
        int height = 42 + Math.max(1, app.getCourts().size()) * 47;
        TablePanel t = table(238, 132, 605, height);
        t.setColumns(new TablePanel.Column[]{
                new TablePanel.Column("ID", 13, false, false),
                new TablePanel.Column("Court", 78, false, true),
                new TablePanel.Column("Type", 203, false, false),
                new TablePanel.Column("Price an hour", 383, true, false),
                new TablePanel.Column("Bookings", 468, true, false),
                new TablePanel.Column("Actions", 492, false, false)
        });
        t.setActionsX(498);
        t.setEmptyMessage("No courts yet.");

        List<TablePanel.Row> rows = new ArrayList<>();
        for (Court court : app.getCourts()) {
            int count = app.bookingCountForCourt(court);
            List<TablePanel.Action> actions = new ArrayList<>();
            actions.add(new TablePanel.Action("Edit", () -> {
                setEditing(court);
                onShow();
            }));
            actions.add(new TablePanel.Action("Delete", () -> deleteCourt(court, count)));
            rows.add(new TablePanel.Row(new String[]{
                    court.getId(), court.getName(), court.getType(),
                    Format.rs(court.getPricePerHour()), String.valueOf(count), null
            }, actions));
        }
        t.setRows(rows);
        stretchWidth(t);
    }

    private void deleteCourt(Court court, int count) {
        if (count > 0) {
            Dialogs.info(this, "Court in use",
                    court.getName() + " has " + plural(count, "booking")
                            + ", so it cannot be deleted. Move or delete it first.", "OK");
            return;
        }
        if (saveWithRetry(() -> app.deleteCourt(court))) {
            if (editing == court) {
                setEditing(null);
            }
        }
        onShow();
    }

    private void buildForm() {
        card(860, 132, 322, 654);
        heading(editing == null ? "Add a court" : "Edit court", 881, 154, 280);

        bold("Court name *", 881, 190, 200);
        JTextField name = field(881, 215, 280, 44);
        name.setText(value(0, editing == null ? "" : editing.getName()));
        fieldError("name", name, 881, 266, 280);

        bold("Type *", 881, 316, 200);
        JComboBox<String> type = combo(881, 341, 280, 44, new String[]{"Indoor", "Outdoor"});
        type.setSelectedItem(value(1, editing == null ? "Indoor" : editing.getType()));

        bold("Price an hour (Rs) *", 881, 400, 200);
        JTextField price = field(881, 424, 280, 44);
        price.setText(value(2, editing == null ? "" : String.valueOf(editing.getPricePerHour())));
        fieldError("price", price, 881, 475, 280);

        bold("Opening time *", 881, 507, 200);
        JTextField open = field(881, 532, 280, 44);
        open.setText(value(3, editing == null ? "06:00" : Format.time(editing.getOpeningTime())));
        fieldError("open", open, 881, 583, 280);

        bold("Closing time *", 881, 615, 200);
        JTextField close = field(881, 639, 280, 44);
        close.setText(value(4, editing == null ? "21:00" : Format.time(editing.getClosingTime())));
        if (errors.containsKey("close")) {
            markInvalid(close);
            error(errors.get("close"), 881, 690, 280);
        } else {
            muted("After the opening time", 881, 690, 280);
        }

        button("Save court", 881, 721, 120, 44, true,
                e -> save(name, type, price, open, close));
        button("Clear", 1017, 721, 81, 44, false, e -> {
            setEditing(null);
            onShow();
        });
    }

    private void save(JTextField name, JComboBox<String> type, JTextField price,
                      JTextField open, JTextField close) {
        draft = new String[]{
                name.getText().trim(), (String) type.getSelectedItem(),
                price.getText().trim(), open.getText().trim(), close.getText().trim()
        };
        errors.clear();

        if (Validate.isEmpty(draft[0])) {
            errors.put("name", "Court name cannot be empty.");
        } else if (app.isCourtNameTaken(draft[0], editing == null ? null : editing.getId())) {
            errors.put("name", "This court already exists. Use a different name.");
        }

        Integer priceValue = Validate.parseWholeNumber(draft[2]);
        if (priceValue == null) {
            errors.put("price", "Price must be a whole number.");
        } else if (priceValue < 0) {
            errors.put("price", "Price cannot be negative.");
        }

        LocalTime openTime = Validate.parseTime(draft[3]);
        if (openTime == null) {
            errors.put("open", "Use HH:MM, such as 06:00.");
        }
        LocalTime closeTime = Validate.parseTime(draft[4]);
        if (closeTime == null) {
            errors.put("close", "Use HH:MM, such as 21:00.");
        } else if (openTime != null && !closeTime.isAfter(openTime)) {
            errors.put("close", "Closing time must be after the opening time.");
        }

        if (!errors.isEmpty()) {
            onShow(); // show the errors, keep what was typed
            return;
        }

        final int finalPrice = priceValue;
        final LocalTime finalOpen = openTime;
        final LocalTime finalClose = closeTime;
        boolean saved = saveWithRetry(() -> {
            if (editing == null) {
                app.createCourt(draft[0], draft[1], finalPrice, finalOpen, finalClose);
            } else {
                app.updateCourt(editing, draft[0], draft[1], finalPrice, finalOpen, finalClose);
            }
        });
        if (saved) {
            setEditing(null);
        }
        onShow();
    }

    // Shows a red error under a field if that field has one.
    private void fieldError(String key, JTextField field, int px, int py, int w) {
        if (errors.containsKey(key)) {
            markInvalid(field);
            error(errors.get(key), px, py, w);
        }
    }

    // The value to show in a field: what was typed (after a failed save),
    // otherwise the record being edited, otherwise a default.
    private String value(int index, String fallback) {
        if (draft != null) {
            return draft[index];
        }
        return fallback;
    }
}
