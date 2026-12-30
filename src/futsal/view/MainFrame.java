package futsal.view;

import futsal.controller.AppController;
import futsal.model.Booking;
import futsal.model.Court;
import futsal.model.Customer;
import futsal.store.StorageException;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

// The one window. It keeps every screen in a CardLayout and switches between
// them. It also loads the records when the app starts.
public class MainFrame extends JFrame {

    // The names used to switch between screens.
    public static final String LOGIN = "login";
    public static final String CREATE_ACCOUNT = "createAccount";
    public static final String ADMIN_HOME = "adminHome";
    public static final String ADMIN_DASHBOARD = "adminDashboard";
    public static final String COURTS = "courts";
    public static final String PAYMENTS = "payments";
    public static final String BOOKINGS = "bookings";
    public static final String BOOKING_FORM = "bookingForm";
    public static final String SEARCH_SORT = "searchSort";
    public static final String CUSTOMERS = "customers";
    public static final String CUSTOMER_FORM = "customerForm";
    public static final String CUST_DASHBOARD = "custDashboard";
    public static final String BOOK = "book";
    public static final String MY_BOOKINGS = "myBookings";
    public static final String PAY = "pay";

    private final CardLayout cards = new CardLayout();
    private final Map<String, Screen> screens = new HashMap<>();
    private String currentName = LOGIN;

    // The deck holds all the screens. Its preferred size follows the screen that
    // is showing. It also fills the scroll pane's width (and height) when the
    // window is bigger than that screen, so the screens can spread to fill the
    // space; when the window is smaller, scrollbars appear instead.
    private final class DeckPanel extends JPanel implements Scrollable {
        DeckPanel() {
            setLayout(cards);
        }

        private Dimension content() {
            Screen s = screens.get(currentName);
            return s != null ? s.getPreferredSize() : new Dimension(1200, 764);
        }

        @Override
        public Dimension getPreferredSize() {
            return content();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return content();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle v, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle v, int orientation, int direction) {
            return orientation == SwingConstants.VERTICAL ? v.height : v.width;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport && getParent().getWidth() > content().width;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport && getParent().getHeight() > content().height;
        }
    }

    private final DeckPanel deck = new DeckPanel();
    private JScrollPane scroll;

    // Screens keep their natural size, so the scale is always 1.
    public double getScale() {
        return 1.0;
    }

    private final AppController app = new AppController();

    // Forms that need to be told what they are working on before they show.
    private BookingFormPanel bookingForm;
    private CustomerFormPanel customerForm;
    private PayPanel payPanel;
    private CourtsPanel courtsPanel;

    public MainFrame() {
        setTitle("Futsal Court Booking");

        // Load the saved records (or create the four courts on the first run).
        try {
            app.start();
        } catch (StorageException e) {
            Dialogs.info(deck, "Could not open the data",
                    "The records could not be loaded. The app will still run, "
                            + "but saving may not work until the data folder is free.", "OK");
        }

        addScreen(LOGIN, new LoginPanel(this, app));
        addScreen(CREATE_ACCOUNT, new CreateAccountPanel(this, app));
        addScreen(ADMIN_HOME, new AdminHomePanel(this, app));
        addScreen(ADMIN_DASHBOARD, new AdminDashboardPanel(this, app));

        courtsPanel = new CourtsPanel(this, app);
        addScreen(COURTS, courtsPanel);
        addScreen(PAYMENTS, new PaymentsPanel(this, app));
        addScreen(BOOKINGS, new BookingsPanel(this, app));

        bookingForm = new BookingFormPanel(this, app);
        addScreen(BOOKING_FORM, bookingForm);
        addScreen(SEARCH_SORT, new SearchSortPanel(this, app));
        addScreen(CUSTOMERS, new CustomersPanel(this, app));

        customerForm = new CustomerFormPanel(this, app);
        addScreen(CUSTOMER_FORM, customerForm);
        addScreen(CUST_DASHBOARD, new CustomerDashboardPanel(this, app));
        addScreen(BOOK, new BookCourtPanel(this, app));
        addScreen(MY_BOOKINGS, new MyBookingsPanel(this, app));

        payPanel = new PayPanel(this, app);
        addScreen(PAY, payPanel);

        // The whole app sits in a scroll pane, so if the window is smaller than
        // a screen's content, scrollbars appear and nothing is cut off. The
        // screens keep their natural size (text and buttons do not change size).
        scroll = new JScrollPane(deck,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.PAGE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);

        setContentPane(scroll);
        setResizable(true);
        show(LOGIN);
        pack();
        setMinimumSize(new Dimension(640, 480));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }

    private void addScreen(String name, Screen screen) {
        screens.put(name, screen);
        deck.add(screen, name);
    }

    // Rebuilds the screen with fresh data, then shows it.
    public void show(String name) {
        currentName = name;
        Screen screen = screens.get(name);
        screen.onShow();
        cards.show(deck, name);
        // the new screen may be a different size, so refresh the scrollbars
        deck.revalidate();
        if (scroll != null) {
            scroll.getViewport().setViewPosition(new java.awt.Point(0, 0));
        }
    }

    // --- Navigation helpers that carry a record to a form ------------------

    public void openBookingForm(Booking editing) {
        bookingForm.setEditing(editing);
        show(BOOKING_FORM);
    }

    public void openCustomerForm(Customer editing) {
        customerForm.setEditing(editing);
        show(CUSTOMER_FORM);
    }

    public void openPay(Booking booking) {
        payPanel.setBooking(booking);
        show(PAY);
    }

    public void openCourtEdit(Court court) {
        courtsPanel.setEditing(court);
        show(COURTS);
    }
}
