package futsal.model;

import java.time.LocalDate;
import java.util.LinkedList;

// A customer who can log in and book courts.
public class Customer {

    private String id;            // like U001
    private String name;
    private String username;      // unique, used to log in
    private String phone;         // kept as text so leading zeros are safe
    private String email;
    private String password;
    private LocalDate dateOfBirth;

    // The spec asks for a LinkedList of each customer's bookings.
    // It is filled in by the controller after records load; it is not saved to file.
    private final LinkedList<Booking> bookings = new LinkedList<>();

    public Customer(String id, String name, String username, String phone,
                    String email, String password, LocalDate dateOfBirth) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.phone = phone;
        this.email = email;
        this.password = password;
        this.dateOfBirth = dateOfBirth;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public LinkedList<Booking> getBookings() {
        return bookings;
    }
}
