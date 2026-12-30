package futsal.view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

// A white panel with a rounded outline. The outline is drawn by filling a
// border-coloured shape and then a slightly smaller white shape inside it.
// This is used instead of drawRoundRect, which gets cut off at 125% scaling.
public class RoundedPanel extends JPanel {

    private Color borderColor = Theme.BORDER;

    public RoundedPanel() {
        super(null);
        setOpaque(false);
        setBackground(Theme.WHITE);
    }

    // Lets a few places (like the error banner) use a different outline colour.
    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(borderColor);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
        g2.setColor(getBackground());
        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 6, 6);
    }
}
