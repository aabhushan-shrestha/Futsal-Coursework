package futsal.store;

import futsal.model.Booking;
import futsal.model.Court;
import futsal.model.Customer;
import futsal.model.Payment;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Reads and writes the records as plain text files in the "data" folder.
// One record per line, with fields separated by a bar "|".
// The controller uses this class; the views never touch files.
public class DataStore {

    private static final String SEP = "|";          // field separator
    private static final String SPLIT = "\\|";       // same separator for splitting (regex)

    private final File folder;
    private final File courtsFile;
    private final File customersFile;
    private final File bookingsFile;
    private final File paymentsFile;

    public DataStore(String folderName) {
        this.folder = new File(folderName);
        this.courtsFile = new File(folder, "courts.txt");
        this.customersFile = new File(folder, "customers.txt");
        this.bookingsFile = new File(folder, "bookings.txt");
        this.paymentsFile = new File(folder, "payments.txt");
    }

    // True when the app has been run before (the courts file already exists).
    public boolean hasData() {
        return courtsFile.exists();
    }

    // Makes sure the data folder is there before we save.
    public void ensureFolder() throws StorageException {
        if (!folder.exists() && !folder.mkdirs()) {
            throw new StorageException("The data folder could not be created.");
        }
    }

    // --- Loading -----------------------------------------------------------
    // Each loader reads line by line and skips any line it cannot understand,
    // so one damaged line does not stop the whole file from loading.

    public List<Court> loadCourts() {
        List<Court> list = new ArrayList<>();
        for (String line : readLines(courtsFile)) {
            String[] p = line.split(SPLIT, -1);
            if (p.length < 6) {
                continue;
            }
            try {
                list.add(new Court(p[0], p[1], p[2], Integer.parseInt(p[3]),
                        LocalTime.parse(p[4]), LocalTime.parse(p[5])));
            } catch (RuntimeException ignore) {
                // skip a bad court line
            }
        }
        return list;
    }

    public List<Customer> loadCustomers() {
        List<Customer> list = new ArrayList<>();
        for (String line : readLines(customersFile)) {
            String[] p = line.split(SPLIT, -1);
            if (p.length < 7) {
                continue;
            }
            try {
                list.add(new Customer(p[0], p[1], p[2], p[3], p[4], p[5],
                        LocalDate.parse(p[6])));
            } catch (RuntimeException ignore) {
                // skip a bad customer line
            }
        }
        return list;
    }

    // Bookings need their customer and court, so we pass in look-up maps.
    public List<Booking> loadBookings(Map<String, Customer> customersById,
                                      Map<String, Court> courtsById) {
        List<Booking> list = new ArrayList<>();
        for (String line : readLines(bookingsFile)) {
            String[] p = line.split(SPLIT, -1);
            if (p.length < 9) {
                continue;
            }
            try {
                Customer customer = customersById.get(p[1]);
                Court court = courtsById.get(p[2]);
                if (customer == null || court == null) {
                    continue; // the booking points to a record that is gone
                }
                list.add(new Booking(p[0], customer, court, LocalDate.parse(p[3]),
                        LocalTime.parse(p[4]), Integer.parseInt(p[5]),
                        Integer.parseInt(p[6]), p[7], p[8]));
            } catch (RuntimeException ignore) {
                // skip a bad booking line
            }
        }
        return list;
    }

    public List<Payment> loadPayments() {
        List<Payment> list = new ArrayList<>();
        for (String line : readLines(paymentsFile)) {
            String[] p = line.split(SPLIT, -1);
            if (p.length < 6) {
                continue;
            }
            try {
                list.add(new Payment(p[0], p[1], Integer.parseInt(p[2]), p[3],
                        LocalDate.parse(p[4]), LocalDate.parse(p[5])));
            } catch (RuntimeException ignore) {
                // skip a bad payment line
            }
        }
        return list;
    }

    // --- Saving ------------------------------------------------------------

    public void saveCourts(List<Court> courts) throws StorageException {
        List<String> lines = new ArrayList<>();
        for (Court c : courts) {
            lines.add(join(c.getId(), c.getName(), c.getType(),
                    String.valueOf(c.getPricePerHour()),
                    c.getOpeningTime().toString(), c.getClosingTime().toString()));
        }
        writeLines(courtsFile, lines);
    }

    public void saveCustomers(List<Customer> customers) throws StorageException {
        List<String> lines = new ArrayList<>();
        for (Customer c : customers) {
            lines.add(join(c.getId(), c.getName(), c.getUsername(), c.getPhone(),
                    c.getEmail(), c.getPassword(), c.getDateOfBirth().toString()));
        }
        writeLines(customersFile, lines);
    }

    public void saveBookings(List<Booking> bookings) throws StorageException {
        List<String> lines = new ArrayList<>();
        for (Booking b : bookings) {
            lines.add(join(b.getId(), b.getCustomer().getId(), b.getCourt().getId(),
                    b.getDate().toString(), b.getStartTime().toString(),
                    String.valueOf(b.getHours()), String.valueOf(b.getPrice()),
                    b.getPaymentStatus(), b.getNote()));
        }
        writeLines(bookingsFile, lines);
    }

    public void savePayments(List<Payment> payments) throws StorageException {
        List<String> lines = new ArrayList<>();
        for (Payment pay : payments) {
            lines.add(join(pay.getBookingId(), pay.getMethod(),
                    String.valueOf(pay.getAmount()), pay.getTransactionId(),
                    pay.getPaymentDate().toString(), pay.getDateSent().toString()));
        }
        writeLines(paymentsFile, lines);
    }

    // --- Small helpers -----------------------------------------------------

    // Reads all lines of a file; returns an empty list if the file is missing
    // or cannot be read, so loading never throws.
    private List<String> readLines(File file) {
        List<String> lines = new ArrayList<>();
        if (!file.exists()) {
            return lines;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
        } catch (IOException ignore) {
            // a missing or locked file just reads as empty
        }
        return lines;
    }

    // Writes all lines, making the folder first. Throws if the file is locked.
    private void writeLines(File file, List<String> lines) throws StorageException {
        ensureFolder();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new StorageException("The records file could not be written.", e);
        }
    }

    // Joins fields with the separator, after cleaning each one so a stray
    // bar or line break cannot break the file format.
    private String join(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(SEP);
            }
            sb.append(clean(fields[i]));
        }
        return sb.toString();
    }

    private String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", " ").replace("\r", " ").replace("\n", " ");
    }
}
