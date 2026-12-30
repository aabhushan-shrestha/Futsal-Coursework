package futsal.controller;

import futsal.model.Booking;
import futsal.model.Court;
import futsal.model.Customer;
import futsal.model.Payment;
import futsal.store.DataStore;
import futsal.store.StorageException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Stack;

// The one controller that holds all the records in memory and does the work.
// The views call these methods; they never read or write files themselves.
public class AppController {

    // The built-in admin account (the spec gives these fixed details).
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_CUSTOMER = "customer";

    private final DataStore store = new DataStore("data");

    // --- The data structures the coursework asks for ----------------------
    private final ArrayList<Court> courts = new ArrayList<>();
    private final ArrayList<Customer> customers = new ArrayList<>();
    private final ArrayList<Booking> bookings = new ArrayList<>();   // all bookings
    private final ArrayList<Payment> payments = new ArrayList<>();

    private final Stack<Booking> undoStack = new Stack<>();          // undo delete
    private final Queue<Booking> recentlyAdded = new LinkedList<>(); // last 5 added
    private final Queue<Booking> waitingPayments = new LinkedList<>(); // oldest first

    // Who is logged in right now.
    private String role = null;
    private Customer currentCustomer = null;

    // A tiny value holder for one bar on the dashboard chart.
    public static class Bar {
        public final String label;
        public final int value;
        public Bar(String label, int value) {
            this.label = label;
            this.value = value;
        }
    }

    // --- Start up ----------------------------------------------------------

    // Loads the records, or sets up the starting data on the very first run.
    public void start() throws StorageException {
        if (!store.hasData()) {
            seedCourts();
            store.saveCourts(courts);
            seedSampleData();
            return;
        }
        courts.addAll(store.loadCourts());
        customers.addAll(store.loadCustomers());

        Map<String, Customer> customersById = new HashMap<>();
        for (Customer c : customers) {
            customersById.put(c.getId(), c);
        }
        Map<String, Court> courtsById = new HashMap<>();
        for (Court c : courts) {
            courtsById.put(c.getId(), c);
        }

        bookings.addAll(store.loadBookings(customersById, courtsById));
        payments.addAll(store.loadPayments());

        linkBookingsToCustomers();
        rebuildRecentlyAdded();
        rebuildWaitingPayments();
    }

    // The four courts that exist on first run.
    private void seedCourts() {
        LocalTime open = LocalTime.of(6, 0);
        LocalTime close = LocalTime.of(21, 0);
        courts.add(new Court("C01", "Court A", "Indoor", 1500, open, close));
        courts.add(new Court("C02", "Court B", "Outdoor", 1200, open, close));
        courts.add(new Court("C03", "Court C", "Indoor", 1800, open, close));
        courts.add(new Court("C04", "Court D", "Outdoor", 1000, open, close));
    }

    // Some sample customers and bookings, created only on the very first run so
    // the admin dashboard has real data to show straight away. These go through
    // the normal create methods, so they get proper ids, are saved to the files,
    // and behave exactly like records the user adds later (edit, delete, undo).
    private void seedSampleData() throws StorageException {
        Customer aarav = createCustomer("Aarav Shrestha", "aarav", "9800000001",
                "aarav@example.com", "pass1234", LocalDate.of(2001, 3, 12));
        Customer sita = createCustomer("Sita Gurung", "sita", "9800000002",
                "sita@example.com", "pass1234", LocalDate.of(2000, 7, 22));
        Customer bikash = createCustomer("Bikash Thapa", "bikash", "9800000003",
                "bikash@example.com", "pass1234", LocalDate.of(1999, 11, 5));
        Customer priya = createCustomer("Priya Rai", "priya", "9800000004",
                "priya@example.com", "pass1234", LocalDate.of(2002, 1, 30));
        Customer kiran = createCustomer("Kiran Magar", "kiran", "9800000005",
                "kiran@example.com", "pass1234", LocalDate.of(2001, 9, 18));

        Court a = findCourtByName("Court A");
        Court b = findCourtByName("Court B");
        Court c = findCourtByName("Court C");
        Court d = findCourtByName("Court D");
        LocalDate today = LocalDate.now();

        // Dates are spread around today so the weekly/monthly figures are useful.
        Booking b1 = createBooking(aarav, a, today.minusDays(10), LocalTime.of(18, 0), 1,
                priceFor(a, 1), Booking.UNPAID, "Evening game");
        Booking b2 = createBooking(sita, b, today.minusDays(3), LocalTime.of(7, 0), 2,
                priceFor(b, 2), Booking.UNPAID, "Morning practice");
        Booking b3 = createBooking(bikash, c, today.minusDays(1), LocalTime.of(19, 0), 1,
                priceFor(c, 1), Booking.UNPAID, "");
        createBooking(priya, a, today, LocalTime.of(17, 0), 1,
                priceFor(a, 1), Booking.UNPAID, "Team trial");
        createBooking(kiran, d, today.plusDays(2), LocalTime.of(16, 0), 2,
                priceFor(d, 2), Booking.UNPAID, "Friendly match");
        Booking b6 = createBooking(aarav, b, today.plusDays(5), LocalTime.of(18, 0), 1,
                priceFor(b, 1), Booking.UNPAID, "");
        createBooking(sita, c, today.plusDays(12), LocalTime.of(8, 0), 1,
                priceFor(c, 1), Booking.UNPAID, "");
        createBooking(bikash, a, today.plusDays(20), LocalTime.of(20, 0), 1,
                priceFor(a, 1), Booking.UNPAID, "Late slot");

        // Two are already paid; two are waiting for the admin to confirm.
        sendPayment(b1, "eSewa", b1.getPrice(), "TXN-1001", today.minusDays(10));
        confirmPayment(b1);
        sendPayment(b2, "Khalti", b2.getPrice(), "TXN-1002", today.minusDays(3));
        confirmPayment(b2);
        sendPayment(b3, "Bank transfer", b3.getPrice(), "TXN-1003", today.minusDays(1));
        sendPayment(b6, "eSewa", b6.getPrice(), "TXN-1006", today);
    }

    // Puts each booking into its customer's LinkedList of bookings.
    private void linkBookingsToCustomers() {
        for (Customer c : customers) {
            c.getBookings().clear();
        }
        for (Booking b : bookings) {
            b.getCustomer().getBookings().add(b);
        }
    }

    // --- Login -------------------------------------------------------------

    // Returns the role on success, or null if the details are wrong.
    public String login(String username, String password) {
        if (ADMIN_USERNAME.equals(username) && ADMIN_PASSWORD.equals(password)) {
            role = ROLE_ADMIN;
            currentCustomer = null;
            return role;
        }
        for (Customer c : customers) {
            if (c.getUsername().equals(username) && c.getPassword().equals(password)) {
                role = ROLE_CUSTOMER;
                currentCustomer = c;
                return role;
            }
        }
        return null;
    }

    public void logout() {
        role = null;
        currentCustomer = null;
    }

    public String getRole() {
        return role;
    }

    public Customer getCurrentCustomer() {
        return currentCustomer;
    }

    // "Admin" or the customer's full name (used in the sidebar footer).
    public String getCurrentFullName() {
        return currentCustomer == null ? "Admin" : currentCustomer.getName();
    }

    // "Admin" or the customer's first name (used in the welcome heading).
    public String getCurrentFirstName() {
        if (currentCustomer == null) {
            return "Admin";
        }
        String name = currentCustomer.getName().trim();
        int space = name.indexOf(' ');
        return space == -1 ? name : name.substring(0, space);
    }

    // --- Simple getters ----------------------------------------------------

    public ArrayList<Court> getCourts() {
        return courts;
    }

    public ArrayList<Customer> getCustomers() {
        return customers;
    }

    public ArrayList<Booking> getBookings() {
        return bookings;
    }

    public ArrayList<Payment> getPayments() {
        return payments;
    }

    public Court findCourtById(String id) {
        for (Court c : courts) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    public Court findCourtByName(String name) {
        for (Court c : courts) {
            if (c.getName().equalsIgnoreCase(name)) {
                return c;
            }
        }
        return null;
    }

    public Customer findCustomerById(String id) {
        for (Customer c : customers) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    public Customer findCustomerByName(String name) {
        for (Customer c : customers) {
            if (c.getName().equalsIgnoreCase(name)) {
                return c;
            }
        }
        return null;
    }

    public Booking findBookingById(String id) {
        for (Booking b : bookings) {
            if (b.getId().equals(id)) {
                return b;
            }
        }
        return null;
    }

    public Payment findPaymentByBooking(String bookingId) {
        // the latest payment for that booking
        Payment match = null;
        for (Payment p : payments) {
            if (p.getBookingId().equals(bookingId)) {
                match = p;
            }
        }
        return match;
    }

    // --- Uniqueness checks -------------------------------------------------

    public boolean isUsernameTaken(String username, String exceptCustomerId) {
        if (ADMIN_USERNAME.equalsIgnoreCase(username)) {
            return true; // "admin" is reserved
        }
        for (Customer c : customers) {
            if (c.getUsername().equalsIgnoreCase(username) && !c.getId().equals(exceptCustomerId)) {
                return true;
            }
        }
        return false;
    }

    public boolean isCourtNameTaken(String name, String exceptCourtId) {
        for (Court c : courts) {
            if (c.getName().equalsIgnoreCase(name) && !c.getId().equals(exceptCourtId)) {
                return true;
            }
        }
        return false;
    }

    // --- Customers: create, edit, delete -----------------------------------

    public Customer createCustomer(String name, String username, String phone, String email,
                                   String password, LocalDate dob) throws StorageException {
        Customer c = new Customer(nextCustomerId(), name, username, phone, email, password, dob);
        customers.add(c);
        try {
            store.saveCustomers(customers);
        } catch (StorageException e) {
            customers.remove(c); // nothing has been saved
            throw e;
        }
        return c;
    }

    public void updateCustomer(Customer c, String name, String username, String phone,
                               String email, String password, LocalDate dob) throws StorageException {
        // remember the old values so we can roll back if the save fails
        String oName = c.getName(), oUser = c.getUsername(), oPhone = c.getPhone();
        String oEmail = c.getEmail(), oPass = c.getPassword();
        LocalDate oDob = c.getDateOfBirth();

        c.setName(name);
        c.setUsername(username);
        c.setPhone(phone);
        c.setEmail(email);
        if (password != null && !password.isEmpty()) {
            c.setPassword(password);
        }
        c.setDateOfBirth(dob);
        try {
            store.saveCustomers(customers);
        } catch (StorageException e) {
            c.setName(oName);
            c.setUsername(oUser);
            c.setPhone(oPhone);
            c.setEmail(oEmail);
            c.setPassword(oPass);
            c.setDateOfBirth(oDob);
            throw e;
        }
    }

    public int bookingCountForCustomer(Customer c) {
        return c.getBookings().size();
    }

    // Only allowed when the customer has no bookings (checked by the view).
    public void deleteCustomer(Customer c) throws StorageException {
        int index = customers.indexOf(c);
        customers.remove(c);
        try {
            store.saveCustomers(customers);
        } catch (StorageException e) {
            customers.add(index, c);
            throw e;
        }
    }

    // --- Courts: create, edit, delete --------------------------------------

    public void createCourt(String name, String type, int pricePerHour,
                            LocalTime open, LocalTime close) throws StorageException {
        Court c = new Court(nextCourtId(), name, type, pricePerHour, open, close);
        courts.add(c);
        try {
            store.saveCourts(courts);
        } catch (StorageException e) {
            courts.remove(c);
            throw e;
        }
    }

    public void updateCourt(Court c, String name, String type, int pricePerHour,
                            LocalTime open, LocalTime close) throws StorageException {
        String oName = c.getName(), oType = c.getType();
        int oPrice = c.getPricePerHour();
        LocalTime oOpen = c.getOpeningTime(), oClose = c.getClosingTime();

        c.setName(name);
        c.setType(type);
        c.setPricePerHour(pricePerHour);
        c.setOpeningTime(open);
        c.setClosingTime(close);
        try {
            store.saveCourts(courts);
        } catch (StorageException e) {
            c.setName(oName);
            c.setType(oType);
            c.setPricePerHour(oPrice);
            c.setOpeningTime(oOpen);
            c.setClosingTime(oClose);
            throw e;
        }
    }

    public int bookingCountForCourt(Court court) {
        int count = 0;
        for (Booking b : bookings) {
            if (b.getCourt() == court) {
                count++;
            }
        }
        return count;
    }

    // Only allowed when the court has no bookings (checked by the view).
    public void deleteCourt(Court court) throws StorageException {
        int index = courts.indexOf(court);
        courts.remove(court);
        try {
            store.saveCourts(courts);
        } catch (StorageException e) {
            courts.add(index, court);
            throw e;
        }
    }

    // --- Bookings ----------------------------------------------------------

    public int priceFor(Court court, int hours) {
        return court.getPricePerHour() * hours;
    }

    // The overlap rule: two bookings on the same court and day must not share
    // any time. When editing, the booking being edited is ignored.
    public boolean overlaps(Court court, LocalDate date, LocalTime start, int hours,
                            String exceptBookingId) {
        LocalTime end = start.plusHours(hours);
        for (Booking b : bookings) {
            if (b.getId().equals(exceptBookingId)) {
                continue;
            }
            if (b.getCourt() == court && b.getDate().isEqual(date)) {
                // they clash if one starts before the other ends, both ways
                if (start.isBefore(b.getEndTime()) && b.getStartTime().isBefore(end)) {
                    return true;
                }
            }
        }
        return false;
    }

    public Booking createBooking(Customer customer, Court court, LocalDate date, LocalTime start,
                                 int hours, int price, String status, String note)
            throws StorageException {
        Booking b = new Booking(nextBookingId(), customer, court, date, start, hours, price, status, note);
        bookings.add(b);
        customer.getBookings().add(b);
        try {
            store.saveBookings(bookings);
        } catch (StorageException e) {
            bookings.remove(b);
            customer.getBookings().remove(b);
            throw e;
        }
        rebuildRecentlyAdded();
        return b;
    }

    public void updateBooking(Booking b, Customer customer, Court court, LocalDate date,
                              LocalTime start, int hours, int price, String status, String note)
            throws StorageException {
        Customer oCust = b.getCustomer();
        Court oCourt = b.getCourt();
        LocalDate oDate = b.getDate();
        LocalTime oStart = b.getStartTime();
        int oHours = b.getHours(), oPrice = b.getPrice();
        String oStatus = b.getPaymentStatus(), oNote = b.getNote();

        b.setCustomer(customer);
        b.setCourt(court);
        b.setDate(date);
        b.setStartTime(start);
        b.setHours(hours);
        b.setPrice(price);
        b.setPaymentStatus(status);
        b.setNote(note);
        try {
            store.saveBookings(bookings);
        } catch (StorageException e) {
            b.setCustomer(oCust);
            b.setCourt(oCourt);
            b.setDate(oDate);
            b.setStartTime(oStart);
            b.setHours(oHours);
            b.setPrice(oPrice);
            b.setPaymentStatus(oStatus);
            b.setNote(oNote);
            throw e;
        }
        linkBookingsToCustomers(); // the customer may have changed
    }

    // Deletes a booking and remembers it on the undo stack.
    public void deleteBooking(Booking b) throws StorageException {
        int index = bookings.indexOf(b);
        bookings.remove(b);
        b.getCustomer().getBookings().remove(b);
        undoStack.push(b);
        try {
            store.saveBookings(bookings);
        } catch (StorageException e) {
            bookings.add(index, b);
            b.getCustomer().getBookings().add(b);
            undoStack.pop();
            throw e;
        }
        rebuildRecentlyAdded();
        rebuildWaitingPayments();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    // Puts the most recently deleted booking back.
    public Booking undoDelete() throws StorageException {
        if (undoStack.isEmpty()) {
            return null;
        }
        Booking b = undoStack.pop();
        bookings.add(b);
        b.getCustomer().getBookings().add(b);
        try {
            store.saveBookings(bookings);
        } catch (StorageException e) {
            bookings.remove(b);
            b.getCustomer().getBookings().remove(b);
            undoStack.push(b);
            throw e;
        }
        rebuildRecentlyAdded();
        rebuildWaitingPayments();
        return b;
    }

    // --- Payments ----------------------------------------------------------

    // Records payment details and moves the booking from Unpaid to Waiting.
    public void sendPayment(Booking b, String method, int amount, String txnId,
                            LocalDate paymentDate) throws StorageException {
        Payment payment = new Payment(b.getId(), method, amount, txnId, paymentDate, LocalDate.now());
        String oStatus = b.getPaymentStatus();
        payments.add(payment);
        b.setPaymentStatus(Booking.WAITING);
        try {
            store.savePayments(payments);
            store.saveBookings(bookings);
        } catch (StorageException e) {
            payments.remove(payment);
            b.setPaymentStatus(oStatus);
            throw e;
        }
        rebuildWaitingPayments();
    }

    // Admin confirms: Waiting becomes Paid.
    public void confirmPayment(Booking b) throws StorageException {
        String oStatus = b.getPaymentStatus();
        b.setPaymentStatus(Booking.PAID);
        try {
            store.saveBookings(bookings);
        } catch (StorageException e) {
            b.setPaymentStatus(oStatus);
            throw e;
        }
        rebuildWaitingPayments();
    }

    // Admin rejects: Waiting goes back to Unpaid, and the sent details are removed.
    public void rejectPayment(Booking b) throws StorageException {
        String oStatus = b.getPaymentStatus();
        ArrayList<Payment> removed = new ArrayList<>();
        for (Payment p : payments) {
            if (p.getBookingId().equals(b.getId())) {
                removed.add(p);
            }
        }
        payments.removeAll(removed);
        b.setPaymentStatus(Booking.UNPAID);
        try {
            store.saveBookings(bookings);
            store.savePayments(payments);
        } catch (StorageException e) {
            payments.addAll(removed);
            b.setPaymentStatus(oStatus);
            throw e;
        }
        rebuildWaitingPayments();
    }

    // Confirms whichever waiting payment is first in the queue.
    public Booking confirmNextInLine() throws StorageException {
        if (waitingPayments.isEmpty()) {
            return null;
        }
        Booking next = waitingPayments.peek();
        confirmPayment(next); // this also rebuilds the queue
        return next;
    }

    public List<Booking> getWaitingBookings() {
        return new ArrayList<>(waitingPayments);
    }

    // --- Queues kept in step with the records ------------------------------

    // The last five bookings that were added, oldest of the five first.
    private void rebuildRecentlyAdded() {
        recentlyAdded.clear();
        int from = Math.max(0, bookings.size() - 5);
        for (int i = from; i < bookings.size(); i++) {
            recentlyAdded.offer(bookings.get(i)); // enqueue at the back
        }
    }

    // Returns the recently added bookings, newest first, for the dashboard.
    public List<Booking> getRecentlyAdded() {
        ArrayList<Booking> list = new ArrayList<>(recentlyAdded);
        ArrayList<Booking> newestFirst = new ArrayList<>();
        for (int i = list.size() - 1; i >= 0; i--) {
            newestFirst.add(list.get(i));
        }
        return newestFirst;
    }

    // All waiting payments, oldest sent first (the order to confirm them).
    private void rebuildWaitingPayments() {
        waitingPayments.clear();
        ArrayList<Booking> waiting = new ArrayList<>();
        for (Booking b : bookings) {
            if (Booking.WAITING.equals(b.getPaymentStatus())) {
                waiting.add(b);
            }
        }
        // sort by the date the details were sent, oldest first (simple insertion sort)
        for (int i = 1; i < waiting.size(); i++) {
            Booking key = waiting.get(i);
            int j = i - 1;
            while (j >= 0 && sentDateOf(waiting.get(j)).isAfter(sentDateOf(key))) {
                waiting.set(j + 1, waiting.get(j));
                j--;
            }
            waiting.set(j + 1, key);
        }
        for (Booking b : waiting) {
            waitingPayments.offer(b);
        }
    }

    private LocalDate sentDateOf(Booking b) {
        Payment p = findPaymentByBooking(b.getId());
        return p == null ? LocalDate.now() : p.getDateSent();
    }

    // --- Id helpers --------------------------------------------------------

    private String nextCourtId() {
        return "C" + String.format("%02d", nextNumber(courtNumbers()));
    }

    private String nextCustomerId() {
        return "U" + String.format("%03d", nextNumber(customerNumbers()));
    }

    private String nextBookingId() {
        return "B" + String.format("%03d", nextNumber(bookingNumbers()));
    }

    private ArrayList<Integer> courtNumbers() {
        ArrayList<Integer> nums = new ArrayList<>();
        for (Court c : courts) {
            nums.add(numberPart(c.getId()));
        }
        return nums;
    }

    private ArrayList<Integer> customerNumbers() {
        ArrayList<Integer> nums = new ArrayList<>();
        for (Customer c : customers) {
            nums.add(numberPart(c.getId()));
        }
        return nums;
    }

    private ArrayList<Integer> bookingNumbers() {
        ArrayList<Integer> nums = new ArrayList<>();
        for (Booking b : bookings) {
            nums.add(numberPart(b.getId()));
        }
        return nums;
    }

    // The next free number is one more than the biggest used so far.
    private int nextNumber(ArrayList<Integer> used) {
        int max = 0;
        for (int n : used) {
            if (n > max) {
                max = n;
            }
        }
        return max + 1;
    }

    // Pulls the number out of an id like C01 or U001 or B012.
    private int numberPart(String id) {
        try {
            return Integer.parseInt(id.substring(1));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    // --- Statistics (all worked out from the real records) -----------------

    public int totalBookings() {
        return bookings.size();
    }

    // Sum of prices of bookings with the given payment status.
    public int sumByStatus(String status) {
        int total = 0;
        for (Booking b : bookings) {
            if (b.getPaymentStatus().equals(status)) {
                total += b.getPrice();
            }
        }
        return total;
    }

    public int countByStatus(String status) {
        int count = 0;
        for (Booking b : bookings) {
            if (b.getPaymentStatus().equals(status)) {
                count++;
            }
        }
        return count;
    }

    public int totalBookedValue() {
        int total = 0;
        for (Booking b : bookings) {
            total += b.getPrice();
        }
        return total;
    }

    // Everything not yet Paid is still outstanding.
    public int outstandingValue() {
        return totalBookedValue() - sumByStatus(Booking.PAID);
    }

    public int outstandingCount() {
        return bookings.size() - countByStatus(Booking.PAID);
    }

    public ArrayList<Booking> bookingsOn(LocalDate date) {
        ArrayList<Booking> list = new ArrayList<>();
        for (Booking b : bookings) {
            if (b.getDate().isEqual(date)) {
                list.add(b);
            }
        }
        return list;
    }

    public int hoursOn(LocalDate date) {
        int hours = 0;
        for (Booking b : bookingsOn(date)) {
            hours += b.getHours();
        }
        return hours;
    }

    public int bookingCountForCourtName(Court court) {
        return bookingCountForCourt(court);
    }

    // How many customers have at least one booking.
    public int customersWhoBooked() {
        int count = 0;
        for (Customer c : customers) {
            if (!c.getBookings().isEmpty()) {
                count++;
            }
        }
        return count;
    }

    // Bookings this week (Monday to Sunday of the current week).
    public ArrayList<Booking> bookingsThisWeek() {
        LocalDate monday = mondayOf(LocalDate.now());
        LocalDate sunday = monday.plusDays(6);
        ArrayList<Booking> list = new ArrayList<>();
        for (Booking b : bookings) {
            if (!b.getDate().isBefore(monday) && !b.getDate().isAfter(sunday)) {
                list.add(b);
            }
        }
        return list;
    }

    public int valueInMonth(YearMonth month) {
        int total = 0;
        for (Booking b : bookings) {
            if (YearMonth.from(b.getDate()).equals(month)) {
                total += b.getPrice();
            }
        }
        return total;
    }

    public int countInMonth(YearMonth month) {
        int count = 0;
        for (Booking b : bookings) {
            if (YearMonth.from(b.getDate()).equals(month)) {
                count++;
            }
        }
        return count;
    }

    // The four most recent weeks for the weekly bar chart, oldest on the left.
    public ArrayList<Bar> weeklyChart() {
        ArrayList<Bar> bars = new ArrayList<>();
        LocalDate thisMonday = mondayOf(LocalDate.now());
        for (int i = 3; i >= 0; i--) {
            LocalDate monday = thisMonday.minusWeeks(i);
            LocalDate sunday = monday.plusDays(6);
            int value = 0;
            for (Booking b : bookings) {
                if (!b.getDate().isBefore(monday) && !b.getDate().isAfter(sunday)) {
                    value += b.getPrice();
                }
            }
            String label = futsal.util.Format.dateShort(monday) + " to " + futsal.util.Format.dateShort(sunday);
            bars.add(new Bar(label, value));
        }
        return bars;
    }

    // The four most recent months for the monthly bar chart, oldest on the left.
    public ArrayList<Bar> monthlyChart() {
        ArrayList<Bar> bars = new ArrayList<>();
        YearMonth thisMonth = YearMonth.now();
        for (int i = 3; i >= 0; i--) {
            YearMonth month = thisMonth.minusMonths(i);
            bars.add(new Bar(month.getMonth().getDisplayName(
                    java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH), valueInMonth(month)));
        }
        return bars;
    }

    private LocalDate mondayOf(LocalDate date) {
        int daysSinceMonday = date.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        return date.minusDays(daysSinceMonday);
    }
}
