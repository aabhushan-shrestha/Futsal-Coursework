package futsal.model;

import java.time.LocalDate;
import java.time.LocalTime;

// One booking of a court by a customer.
public class Booking {

    // The three payment states a booking can be in.
    public static final String UNPAID = "Unpaid";
    public static final String WAITING = "Waiting";
    public static final String PAID = "Paid";

    private String id;            // like B001
    private Customer customer;
    private Court court;
    private LocalDate date;
    private LocalTime startTime;
    private int hours;            // whole hours, 1 to 3
    private int price;            // court price per hour * hours
    private String paymentStatus; // Unpaid, Waiting or Paid
    private String note;          // optional, up to 200 characters

    public Booking(String id, Customer customer, Court court, LocalDate date,
                   LocalTime startTime, int hours, int price,
                   String paymentStatus, String note) {
        this.id = id;
        this.customer = customer;
        this.court = court;
        this.date = date;
        this.startTime = startTime;
        this.hours = hours;
        this.price = price;
        this.paymentStatus = paymentStatus;
        this.note = note;
    }

    public String getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Court getCourt() {
        return court;
    }

    public void setCourt(Court court) {
        this.court = court;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public int getHours() {
        return hours;
    }

    public void setHours(int hours) {
        this.hours = hours;
    }

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    // The booking ends this many hours after it starts.
    public LocalTime getEndTime() {
        return startTime.plusHours(hours);
    }
}
