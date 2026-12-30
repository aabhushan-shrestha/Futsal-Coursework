package futsal.view;

import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;

// A small white button that shows a hand-drawn calendar icon. It sits next to a
// date field; clicking it opens the calendar picker. The icon is drawn in code
// so we do not need an image file or an external library.
public class CalendarButton extends JButton {

    public CalendarButton() {
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorder(BorderFactory.createEmptyBorder());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // white rounded box with a border (same style as the input boxes)
        g2.setColor(Theme.BORDER);
        g2.fillRoundRect(0, 0, w, h, 8, 8);
        g2.setColor(Theme.WHITE);
        g2.fillRoundRect(1, 1, w - 2, h - 2, 6, 6);

        // the calendar icon, centred
        int iw = 20;
        int ih = 18;
        int ox = (w - iw) / 2;
        int oy = (h - ih) / 2 + 1;

        g2.setColor(Theme.DARK);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(ox, oy, iw, ih, 3, 3); // the body
        g2.fillRect(ox, oy, iw + 1, 5);          // the dark bar at the top
        g2.fillRect(ox + 4, oy - 3, 2, 5);       // left hanger
        g2.fillRect(ox + iw - 5, oy - 3, 2, 5);  // right hanger

        // a few "day" dots so it reads as a calendar
        g2.setColor(Theme.GREY_TEXT);
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                g2.fillRect(ox + 4 + col * 6, oy + 9 + row * 4, 2, 2);
            }
        }
    }
}
