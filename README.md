# Futsal Court Booking System

A desktop application for booking futsal courts, written in **plain Java + Swing**
(no external libraries). It uses an MVC design, saves all data as text files in a
`data/` folder, and implements the required algorithms by hand.

---

## How to run

You need **Java 17 or newer** and **Visual Studio Code** with the Java extension.

1. Download or clone this repository and open its folder in Visual Studio Code.
2. Open `src/futsal/FutsalApp.java`.
3. Click **Run** above the `main()` method.

The main class is `futsal.FutsalApp`.

### First run

On the first run the app creates a `data/` folder and adds four courts:

| Court   | Type    | Price / hour | Open  | Close |
|---------|---------|--------------|-------|-------|
| Court A | Indoor  | Rs 1,500     | 06:00 | 21:00 |
| Court B | Outdoor | Rs 1,200     | 06:00 | 21:00 |
| Court C | Indoor  | Rs 1,800     | 06:00 | 21:00 |
| Court D | Outdoor | Rs 1,000     | 06:00 | 21:00 |

It also adds **5 sample customers and 8 sample bookings** so the dashboard shows
figures straight away. They can be edited and deleted like any other record.
Delete the `data/` folder to start again.

### Logging in

- **Admin:** username `admin`, password `admin123`
- **Sample customers:** `aarav`, `sita`, `bikash`, `priya`, `kiran`, password `pass1234`
- **New customer:** click **Create an account** on the login screen.

---

## Roles and screens

**Admin:** Home, Bookings, Customers, Search and sort, Dashboard, Courts, Payments, Log out.

**Customer:** My dashboard, Book a court, My bookings, Pay, Log out.

---

## Features and rules

- **Accounts:** unique username, valid email, 10-digit phone, real date of birth, and a
  password of at least 8 characters with a number.
- **Bookings:** date from today up to 30 days ahead, start time on the hour and inside
  opening hours, 1 to 3 hours. The price is calculated automatically.
- **Overlap check:** two bookings on one court can never overlap.
- **Payments:** Send makes it *Waiting*, Confirm makes it *Paid*, Reject makes it *Unpaid*.
  "Confirm next in line" takes the oldest waiting payment first.
- **Deleting:** a deleted booking can be brought back with "Undo delete". A court or
  customer that still has bookings cannot be deleted.
- **Search and sort:** partial text search, exact name or date search, and sorting by
  price or date in either order.
- **Saving:** all records are loaded again when the app is reopened. If a save fails, the
  old data is kept and the app offers to try again.
- **Window size:** the layout spreads out in a wider window, and scrollbars appear in a
  smaller one.

---

## How the code is organised (MVC)

```
src/futsal/
├── FutsalApp.java            start-up (main method)
├── model/                    the data records
│   ├── Court.java
│   ├── Customer.java
│   ├── Booking.java
│   └── Payment.java
├── store/                    reading and writing the data files
│   ├── DataStore.java
│   └── StorageException.java
├── util/                     helpers, algorithms and validation
│   ├── Algorithms.java
│   ├── Validate.java
│   └── Format.java
├── controller/               joins the model and the view
│   └── AppController.java
└── view/                     every screen and the shared UI parts
```

The **view** never reads or writes files. It asks the **controller**, which uses
the **store** to load and save the **model** records.

### Main classes

- `FutsalApp`: starts the application and opens the main window.
- `Court`, `Customer`, `Booking`, `Payment`: store the details of each record.
- `DataStore`: loads and saves the records in text files.
- `StorageException`: thrown when a file cannot be saved.
- `Algorithms`: merge sort, binary search and linear search.
- `Validate`: checks the inputs of the forms.
- `Format`: turns numbers and dates into readable text.
- `AppController`: holds the records and handles login, CRUD, payments and statistics.

### View: shared parts

- `MainFrame`: the main window, which switches between screens using `CardLayout`.
- `Screen`: the parent class of all 15 screens.
- `Sidebar`, `TablePanel`, `BarChart`, `Dialogs`, `LinkLabel`: reusable parts.
- `RoundedPanel`, `RoundedButton`, `Theme`: the design, colours and font.
- `CalendarButton`, `CalendarPopup`: the date picker.

### View: screens

- `LoginPanel`, `CreateAccountPanel`
- `AdminHomePanel`, `AdminDashboardPanel`
- `BookingsPanel`, `BookingFormPanel`
- `CustomersPanel`, `CustomerFormPanel`
- `CourtsPanel`, `PaymentsPanel`, `SearchSortPanel`
- `CustomerDashboardPanel`, `BookCourtPanel`, `MyBookingsPanel`, `PayPanel`

---

## Data structures and algorithms used

| Requirement                         | Where it is used                                        |
|-------------------------------------|---------------------------------------------------------|
| `ArrayList` for all bookings        | `AppController` (`bookings`)                            |
| `LinkedList` per customer           | `Customer` (`bookings`)                                 |
| `Stack` for undo delete             | `AppController` (`undoStack`)                           |
| `Queue` for waiting payments        | `AppController` (`waitingPayments`)                     |
| `Queue` for recently added (last 5) | `AppController` (`recentlyAdded`)                       |
| Merge sort (by price or date)       | `Algorithms.mergeSort`                                  |
| Linear search (partial text)        | `Algorithms.linearSearchByName`                         |
| Binary search (exact match)         | `Algorithms.binarySearchByName` / `binarySearchByDate`  |

The sorting and searching algorithms are written by hand, without `Collections.sort`
or `Collections.binarySearch`.