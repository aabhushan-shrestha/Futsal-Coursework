package futsal.model;

import java.time.LocalDate;

// The details a customer enters when they pay for a booking.
// The app only records these details; it does not take real money.
public class Payment {

    private String bookingId;     // which booking this pays for
    private String method;        // like eSewa or Bank transfer
    private int amount;           // in rupees, must equal the booking price
    private String transactionId; // the reference from the customer's receipt
    private LocalDate paymentDate; // the day the customer paid the futsal centre
    private LocalDate dateSent;    // the day these details were sent for confirmation

    public Payment(String bookingId, String method, int amount, String transactionId,
                   LocalDate paymentDate, LocalDate dateSent) {
        this.bookingId = bookingId;
        this.method = method;
        this.amount = amount;
        this.transactionId = transactionId;
        this.paymentDate = paymentDate;
        this.dateSent = dateSent;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public LocalDate getDateSent() {
        return dateSent;
    }

    public void setDateSent(LocalDate dateSent) {
        this.dateSent = dateSent;
    }
}
