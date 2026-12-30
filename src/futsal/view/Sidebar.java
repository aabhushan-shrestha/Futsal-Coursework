package futsal.view;

import futsal.controller.AppController;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

// The white navigation bar shown on the left of every screen after login.
// It shows different links for the admin and for a customer, and highlights
// the page the user is on. Every size is multiplied by the window scale so the
// bar zooms with the rest of the screen.
public class Sidebar extends JPanel {

    private final MainFrame frame;
    private final AppController app;
    private final double scale;
    private JLabel signedIn;
    private RoundedButton logout;

    public Sidebar(MainFrame frame, AppController app, String activeLabel) {
        super(null);
        this.frame = frame;
        this.app = app;
        this.scale = frame.getScale();
        setBounds(0, 0, s(200), s(764));
        setBackground(Theme.WHITE);

        // The links, as {label, screen name} pairs, depend on who is logged in.
        String[][] items;
        if (AppController.ROLE_ADMIN.equals(app.getRole())) {
            items = new String[][]{
                    {"Home", MainFrame.ADMIN_HOME},
                    {"Bookings", MainFrame.BOOKINGS},
                    {"Customers", MainFrame.CUSTOMERS},
                    {"Search and sort", MainFrame.SEARCH_SORT},
                    {"Dashboard", MainFrame.ADMIN_DASHBOARD},
                    {"Courts", MainFrame.COURTS},
                    {"Payments", MainFrame.PAYMENTS}
            };
        } else {
            items = new String[][]{
                    {"My dashboard", MainFrame.CUST_DASHBOARD},
                    {"Book a court", MainFrame.BOOK},
                    {"My bookings", MainFrame.MY_BOOKINGS},
                    {"Pay", MainFrame.PAY}
            };
        }

        // Each link sits 48 design-pixels below the one above it.
        int textY = 33;
        for (String[] item : items) {
            addNavItem(item[0], item[1], textY, item[0].equals(activeLabel));
            textY += 48;
        }

        // Footer: who is signed in, and the log out button. These are pinned to
        // the bottom of the sidebar in positionFooter(), which runs again
        // whenever the sidebar is resized (so they stay at the bottom and the
        // name never overlaps the button, even when it wraps to two lines).
        signedIn = new JLabel("<html>Signed in as " + app.getCurrentFullName() + "</html>");
        signedIn.setFont(Theme.arialFont(Font.PLAIN, sf(13)));
        signedIn.setForeground(Theme.GREY_TEXT);
        signedIn.setVerticalAlignment(SwingConstants.BOTTOM);
        add(signedIn);

        logout = new RoundedButton("Log out");
        logout.setFont(Theme.arialFont(Font.BOLD, sf(15)));
        logout.setBackground(Theme.WHITE);
        logout.setForeground(Theme.DARK);
        logout.addActionListener(e -> {
            app.logout();
            frame.show(MainFrame.LOGIN);
        });
        add(logout);

        positionFooter();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                positionFooter();
            }
        });
    }

    // Places the "signed in" line and the log out button at the bottom of the
    // sidebar, with a gap between them so they never overlap.
    private void positionFooter() {
        int h = getHeight() > 0 ? getHeight() : s(764);
        int logoutH = s(44);
        int logoutY = h - logoutH - s(16);
        logout.setBounds(s(12), logoutY, s(175), logoutH);
        int nameH = s(44); // room for up to two lines
        signedIn.setBounds(s(24), logoutY - nameH - s(6), s(160), nameH);
    }

    private int s(int v) {
        return (int) Math.round(v * scale);
    }

    private int sf(int size) {
        return Math.max(9, s(size));
    }

    // Adds one navigation link. The active one is drawn as a dark pill.
    private void addNavItem(String label, String screen, int textY, boolean active) {
        if (active) {
            RoundedPanel pill = new RoundedPanel();
            pill.setBackground(Theme.DARK);
            pill.setBounds(s(12), s(textY - 13), s(175), s(44));
            add(pill);
            setComponentZOrder(pill, getComponentCount() - 1); // keep the pill behind its text

            JLabel text = new JLabel(label);
            text.setFont(Theme.arialFont(Font.BOLD, sf(14)));
            text.setForeground(Theme.WHITE);
            text.setBounds(s(24), s(textY), s(160), s(17));
            add(text);
            setComponentZOrder(text, 0);
        } else {
            JLabel text = new JLabel(label);
            text.setFont(Theme.arialFont(Font.BOLD, sf(14)));
            text.setForeground(Theme.DARK);
            text.setBounds(s(24), s(textY), s(160), s(17));
            text.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            text.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    frame.show(screen);
                }
            });
            add(text);
        }
    }

    // Paints the white background and the thin divider on the right edge.
    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(Theme.WHITE);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(Theme.BORDER);
        g.fillRect(getWidth() - 1, 0, 1, getHeight());
    }
}
