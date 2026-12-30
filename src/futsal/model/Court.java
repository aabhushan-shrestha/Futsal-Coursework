package futsal.model;

import java.time.LocalTime;

// A futsal court that customers can book.
public class Court {

    private String id;            // like C01
    private String name;          // like Court A
    private String type;          // Indoor or Outdoor
    private int pricePerHour;     // in rupees
    private LocalTime openingTime; // when the court opens, like 06:00
    private LocalTime closingTime; // when the court closes, like 21:00

    public Court(String id, String name, String type, int pricePerHour,
                 LocalTime openingTime, LocalTime closingTime) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.pricePerHour = pricePerHour;
        this.openingTime = openingTime;
        this.closingTime = closingTime;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getPricePerHour() {
        return pricePerHour;
    }

    public void setPricePerHour(int pricePerHour) {
        this.pricePerHour = pricePerHour;
    }

    public LocalTime getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(LocalTime openingTime) {
        this.openingTime = openingTime;
    }

    public LocalTime getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(LocalTime closingTime) {
        this.closingTime = closingTime;
    }
}
