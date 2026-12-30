package futsal.view;

import futsal.controller.AppController;
import futsal.model.Customer;
import futsal.util.Validate;

import java.awt.Component;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// Screen 16: the admin adds or edits a customer, with a red banner and inline
// errors when something needs attention.
public class CustomerFormPanel extends Screen {

    private Customer editing = null;
    private String[] draft = null; // name, username, phone, email, dob, password
    private final Map<String, String> errors = new HashMap<>();

    private JTextField nameField;
    private JTextField usernameField;
    private JTextField phoneField;
    private JTextField emailField;
    private JTextField dobField;
    private JPasswordField passwordField;

    public CustomerFormPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    public void setEditing(Customer customer) {
        this.editing = customer;
        this.draft = null;
        this.errors.clear();
    }

    @Override
    protected void buildUI() {
        sidebar("Customers");

        boolean adding = editing == null;
        title(adding ? "Add a customer" : "Edit customer " + editing.getId(), 238, 76, 400);

        var content = mark();
        int dy = errors.isEmpty() ? 0 : 66;
        if (!errors.isEmpty()) {
            errorBanner(238, 132, 944, 48,
                    plural(errors.size(), "field") + " need attention. Nothing has been saved.");
        }

        card(238, 132 + dy, 944, 449);
        heading("Customer details (* required)", 259, 154 + dy, 400);

        bold("Full name *", 259, 190 + dy, 200);
        nameField = field(259, 215 + dy, 439, 44);
        nameField.setText(value(0, adding ? "" : editing.getName()));
        fieldError("name", nameField, 259, 266 + dy, 439);

        bold("Username *", 722, 190 + dy, 200);
        usernameField = field(722, 215 + dy, 439, 44);
        usernameField.setText(value(1, adding ? "" : editing.getUsername()));
        fieldError("username", usernameField, 722, 266 + dy, 439);

        bold("Phone *", 259, 300 + dy, 200);
        phoneField = field(259, 325 + dy, 439, 44);
        phoneField.setText(value(2, adding ? "" : editing.getPhone()));
        fieldError("phone", phoneField, 259, 376 + dy, 439);

        bold("Email *", 722, 300 + dy, 200);
        emailField = field(722, 325 + dy, 439, 44);
        emailField.setText(value(3, adding ? "" : editing.getEmail()));
        fieldError("email", emailField, 722, 376 + dy, 439);

        bold("Date of birth *", 259, 409 + dy, 200);
        dobField = field(259, 434 + dy, 439, 44);
        dobField.setText(value(4, adding ? "" : editing.getDateOfBirth().toString()));
        if (errors.containsKey("dob")) {
            markInvalid(dobField);
            error(errors.get("dob"), 259, 485 + dy, 439);
        } else {
            muted("YYYY-MM-DD", 259, 485 + dy, 439);
        }

        bold(adding ? "Temporary password *" : "New password", 722, 409 + dy, 250);
        passwordField = password(722, 434 + dy, 439, 44);
        passwordField.setText(value(5, ""));
        if (errors.containsKey("password")) {
            markInvalid(passwordField);
            error(errors.get("password"), 722, 485 + dy, 439);
        } else {
            muted(adding ? "At least 8 characters, with a number"
                    : "Leave blank to keep the current password", 722, 485 + dy, 439);
        }

        button("Save customer", 259, 516 + dy, 150, 44, true, e -> save());
        button("Clear", 426, 516 + dy, 81, 44, false, e -> {
            setEditing(editing);
            onShow();
        });
        button("Cancel", 522, 516 + dy, 92, 44, false, e -> cancel());

        center(content);
    }

    private void save() {
        String name = nameField.getText().trim();
        String username = usernameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String dobText = dobField.getText().trim();
        String password = new String(passwordField.getPassword());

        draft = new String[]{name, username, phone, email, dobText, password};
        errors.clear();

        if (Validate.isEmpty(name)) {
            errors.put("name", "Customer name cannot be empty.");
        }
        if (Validate.isEmpty(username)) {
            errors.put("username", "Username cannot be empty.");
        } else if (app.isUsernameTaken(username, editing == null ? null : editing.getId())) {
            errors.put("username", "This username is taken. Choose another.");
        }
        if (!Validate.isTenDigits(phone)) {
            errors.put("phone", "Phone must have 10 digits. You entered " + Validate.digitCount(phone) + ".");
        }
        if (!Validate.emailLooksValid(email)) {
            errors.put("email", "Enter a full email, such as name@example.com.");
        }
        LocalDate dob = Validate.parseDate(dobText);
        if (dob == null) {
            errors.put("dob", "This date does not exist. Use YYYY-MM-DD.");
        } else if (dob.isAfter(LocalDate.now())) {
            errors.put("dob", "Date of birth cannot be in the future.");
        }

        boolean needPassword = editing == null || !password.isEmpty();
        if (needPassword && !Validate.passwordStrong(password)) {
            errors.put("password", "Use at least 8 characters, with a number.");
        }

        if (!errors.isEmpty()) {
            onShow();
            return;
        }

        final LocalDate finalDob = dob;
        boolean saved = saveWithRetry(() -> {
            if (editing == null) {
                app.createCustomer(name, username, phone, email, password, finalDob);
            } else {
                app.updateCustomer(editing, name, username, phone, email, password, finalDob);
            }
        });
        if (!saved) {
            return;
        }
        setEditing(null);
        frame.show(MainFrame.CUSTOMERS);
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
        frame.show(MainFrame.CUSTOMERS);
    }

    private boolean isDirty() {
        boolean adding = editing == null;
        if (!nameField.getText().trim().equals(adding ? "" : editing.getName())) {
            return true;
        }
        if (!usernameField.getText().trim().equals(adding ? "" : editing.getUsername())) {
            return true;
        }
        if (!phoneField.getText().trim().equals(adding ? "" : editing.getPhone())) {
            return true;
        }
        if (!emailField.getText().trim().equals(adding ? "" : editing.getEmail())) {
            return true;
        }
        if (!dobField.getText().trim().equals(adding ? "" : editing.getDateOfBirth().toString())) {
            return true;
        }
        return passwordField.getPassword().length > 0;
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
}
