package futsal.view;

import futsal.controller.AppController;
import futsal.store.StorageException;
import futsal.util.Validate;

import java.time.LocalDate;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// Screen 2: a customer creates their own account.
public class CreateAccountPanel extends Screen {

    public CreateAccountPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        var content = mark();
        card(270, 83, 680, 690);

        title("Create an account", 303, 118, 300);
        muted("For customers who want to book a court.", 303, 157, 300);

        bold("Full name *", 303, 195, 200);
        JTextField name = field(303, 220, 295, 44);
        JLabel nameNote = error("", 303, 271, 295);
        nameNote.setVisible(false);

        bold("Username *", 622, 195, 200);
        JTextField username = field(622, 220, 295, 44);
        JLabel userNote = error("", 622, 271, 295);
        userNote.setVisible(false);

        bold("Email *", 303, 305, 200);
        JTextField email = field(303, 329, 295, 44);
        JLabel emailNote = error("", 303, 380, 300);
        emailNote.setVisible(false);

        bold("Phone *", 622, 305, 200);
        JTextField phone = field(622, 329, 295, 44);
        JLabel phoneNote = muted("10 digits, numbers only", 622, 380, 295);

        bold("Date of birth", 303, 432, 200);
        bold("Day *", 303, 458, 100);
        JTextField day = field(303, 482, 189, 44);
        bold("Month *", 516, 458, 100);
        JTextField month = field(516, 482, 189, 44);
        bold("Year *", 728, 458, 100);
        JTextField year = field(728, 482, 189, 44);
        JLabel dobNote = error("", 728, 533, 210);
        dobNote.setVisible(false);

        bold("Password *", 303, 585, 200);
        JPasswordField passwordField = password(303, 610, 295, 44);
        JLabel passwordNote = muted("At least 8 characters, with a number", 303, 661, 295);

        bold("Confirm password *", 622, 585, 200);
        JPasswordField confirmField = password(622, 610, 295, 44);
        JLabel confirmNote = error("", 622, 661, 295);
        confirmNote.setVisible(false);

        button("Create account", 303, 696, 153, 44, true, e -> {
            // start clean every time
            markValid(name);
            markValid(username);
            markValid(email);
            markValid(phone);
            markValid(day);
            markValid(month);
            markValid(year);
            markValid(passwordField);
            markValid(confirmField);
            nameNote.setVisible(false);
            userNote.setVisible(false);
            emailNote.setVisible(false);
            dobNote.setVisible(false);
            confirmNote.setVisible(false);
            phoneNote.setForeground(Theme.GREY_TEXT);
            phoneNote.setText("10 digits, numbers only");
            passwordNote.setForeground(Theme.GREY_TEXT);
            passwordNote.setText("At least 8 characters, with a number");

            boolean ok = true;

            String nameText = name.getText().trim();
            if (Validate.isEmpty(nameText)) {
                showError(nameNote, "Full name cannot be empty.");
                markInvalid(name);
                ok = false;
            }

            String userText = username.getText().trim();
            if (Validate.isEmpty(userText)) {
                showError(userNote, "Username cannot be empty.");
                markInvalid(username);
                ok = false;
            } else if (app.isUsernameTaken(userText, null)) {
                showError(userNote, "This username is taken. Choose another.");
                markInvalid(username);
                ok = false;
            }

            String emailText = email.getText().trim();
            if (!Validate.emailLooksValid(emailText)) {
                showError(emailNote, "Enter a full email, such as name@example.com.");
                markInvalid(email);
                ok = false;
            }

            String phoneText = phone.getText().trim();
            if (!Validate.isTenDigits(phoneText)) {
                phoneNote.setForeground(Theme.ERROR);
                phoneNote.setText("Phone must have 10 digits. You entered "
                        + Validate.digitCount(phoneText) + ".");
                markInvalid(phone);
                ok = false;
            }

            LocalDate dob = readDate(day.getText().trim(), month.getText().trim(), year.getText().trim());
            if (dob == null) {
                showError(dobNote, "Enter a real date, such as 2004-08-14.");
                markInvalid(day);
                markInvalid(month);
                markInvalid(year);
                ok = false;
            } else if (dob.isAfter(LocalDate.now())) {
                showError(dobNote, "Date cannot be in the future.");
                markInvalid(day);
                markInvalid(month);
                markInvalid(year);
                ok = false;
            }

            String pass = new String(passwordField.getPassword());
            if (!Validate.passwordStrong(pass)) {
                passwordNote.setForeground(Theme.ERROR);
                passwordNote.setText("Use at least 8 characters, with a number.");
                markInvalid(passwordField);
                ok = false;
            }

            String confirm = new String(confirmField.getPassword());
            if (!confirm.equals(pass)) {
                showError(confirmNote, "Passwords do not match.");
                markInvalid(confirmField);
                ok = false;
            }

            if (!ok) {
                return; // nothing is saved while any field needs attention
            }

            boolean saved = false;
            while (!saved) {
                try {
                    app.createCustomer(nameText, userText, phoneText, emailText, pass, dob);
                    saved = true;
                } catch (StorageException ex) {
                    if (!Dialogs.retry(this, "Could not save",
                            "The records file could not be written. Check that it is not "
                                    + "open in another program, then try again.")) {
                        return;
                    }
                }
            }
            Dialogs.info(this, "Account created",
                    "Your account was created. You can now log in.", "OK");
            frame.show(MainFrame.LOGIN);
        });

        button("Back to login", 472, 696, 135, 44, false, e -> frame.show(MainFrame.LOGIN));

        center(content); // keep the form centred as the window widens
    }

    private void showError(JLabel label, String message) {
        label.setForeground(Theme.ERROR);
        label.setText(message);
        label.setVisible(true);
    }

    // Builds a date from three typed numbers, or null if it is not a real date.
    private LocalDate readDate(String day, String month, String year) {
        Integer d = Validate.parseWholeNumber(day);
        Integer m = Validate.parseWholeNumber(month);
        Integer y = Validate.parseWholeNumber(year);
        if (d == null || m == null || y == null) {
            return null;
        }
        return Validate.parseDate(String.format("%04d-%02d-%02d", y, m, d));
    }
}
