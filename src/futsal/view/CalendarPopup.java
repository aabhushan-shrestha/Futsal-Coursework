package futsal.view;

import futsal.util.Validate;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

// A small month calendar that pops up under a button and writes the day the user
// clicks into a text field as YYYY-MM-DD. Built with plain Swing: the pop-up is a
// JPopupMenu (which closes by itself when you click away) holding a panel of day
// buttons, with arrows to move to the previous or next month.
public class CalendarPopup {

    private final JTextField target;                 // the field we fill in
    private final JPopupMenu popup = new JPopupMenu();
    private final JPanel body = new JPanel(null);
    private YearMonth month;                          // the month on show

    public CalendarPopup(JTextField target) {
        this.target = target;
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        body.setBackground(Theme.WHITE);
        body.setPreferredSize(new Dimension(252, 286));
        popup.add(body);
    }

    // Opens the calendar just below the given button.
    public void showUnder(Component anchor) {
        // Start on the month of whatever the field holds, or this month if empty.
        LocalDate start = parseOrToday(target.getText().trim());
        month = YearMonth.from(start);
        render(start);
        popup.show(anchor, 0, anchor.getHeight() + 2);
    }

    private LocalDate parseOrToday(String text) {
        LocalDate date = Validate.parseDate(text);
        return date != null ? date : LocalDate.now();
    }

    // Draws the header, the weekday labels and the day buttons for "month".
    // "selected" is highlighted when it falls inside the month on show.
    private void render(LocalDate selected) {
        body.removeAll();

        RoundedButton prev = navButton("<");
        prev.setBounds(10, 10, 32, 28);
        prev.addActionListener(e -> {
            month = month.minusMonths(1);
            render(selected);
        });
        body.add(prev);

        JLabel heading = new JLabel(
                month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear(),
                SwingConstants.CENTER);
        heading.setFont(Theme.arialFont(Font.BOLD, 14));
        heading.setForeground(Theme.DARK);
        heading.setBounds(42, 10, 168, 28);
        body.add(heading);

        RoundedButton next = navButton(">");
        next.setBounds(210, 10, 32, 28);
        next.addActionListener(e -> {
            month = month.plusMonths(1);
            render(selected);
        });
        body.add(next);

        // Weekday headings, Monday first (LocalDate counts Monday as day 1).
        String[] days = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};
        for (int i = 0; i < days.length; i++) {
            JLabel d = new JLabel(days[i], SwingConstants.CENTER);
            d.setFont(Theme.arialFont(Font.BOLD, 12));
            d.setForeground(Theme.GREY_TEXT);
            d.setBounds(10 + i * 34, 46, 32, 20);
            body.add(d);
        }

        // One button per day, laid out in a 7-column grid.
        int shift = month.atDay(1).getDayOfWeek().getValue() - 1; // empty cells before day 1
        int daysInMonth = month.lengthOfMonth();
        for (int day = 1; day <= daysInMonth; day++) {
            int cell = shift + (day - 1);
            int row = cell / 7;
            int col = cell % 7;
            LocalDate date = month.atDay(day);
            RoundedButton b = dayButton(String.valueOf(day), date.equals(selected));
            b.setBounds(10 + col * 34, 72 + row * 34, 32, 30);
            b.addActionListener(e -> {
                target.setText(date.toString()); // YYYY-MM-DD
                popup.setVisible(false);
            });
            body.add(b);
        }

        body.revalidate();
        body.repaint();
    }

    // The arrows and day cells use the app's own rounded button so they match
    // the rest of the design (a white box with a border, dark when selected).
    private RoundedButton navButton(String text) {
        RoundedButton b = new RoundedButton(text);
        b.setFont(Theme.arialFont(Font.BOLD, 14));
        b.setBackground(Theme.WHITE);
        b.setForeground(Theme.DARK);
        return b;
    }

    private RoundedButton dayButton(String text, boolean selected) {
        RoundedButton b = new RoundedButton(text);
        b.setFont(Theme.arialFont(Font.PLAIN, 13));
        b.setBackground(selected ? Theme.DARK : Theme.WHITE);
        b.setForeground(selected ? Theme.WHITE : Theme.DARK);
        return b;
    }
}
