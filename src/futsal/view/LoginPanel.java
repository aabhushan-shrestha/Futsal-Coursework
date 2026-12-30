package futsal.view;

import futsal.controller.AppController;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// Screen 1: the login screen. The admin and customers both log in here.
public class LoginPanel extends Screen {

    public LoginPanel(MainFrame frame, AppController app) {
        super(frame, app);
    }

    @Override
    protected void buildUI() {
        var content = mark();
        card(400, 196, 420, 463);

        title("Log in", 433, 231, 160);
        muted("Book a futsal court.", 433, 271, 200);

        bold("Username *", 433, 308, 200);
        JTextField username = field(433, 333, 354, 44);

        bold("Password *", 433, 396, 200);
        JPasswordField password = password(433, 421, 354, 44);

        JLabel errorLabel = error("Username or password is incorrect. Try again.", 433, 484, 354);
        errorLabel.setVisible(false);

        button("Log in", 433, 521, 354, 44, true, e -> {
            String user = username.getText().trim();
            String pass = new String(password.getPassword());
            String role = app.login(user, pass);
            if (role == null) {
                errorLabel.setVisible(true);
            } else if (AppController.ROLE_ADMIN.equals(role)) {
                frame.show(MainFrame.ADMIN_HOME);
            } else {
                frame.show(MainFrame.CUST_DASHBOARD);
            }
        });

        button("Create an account", 433, 583, 354, 44, false,
                e -> frame.show(MainFrame.CREATE_ACCOUNT));

        center(content); // keep the login card centred as the window widens
    }
}
