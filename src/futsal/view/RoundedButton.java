package futsal.view;

import java.awt.Font;
import javax.swing.JButton;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class RoundedButton extends JButton {
    
    public RoundedButton(String text) {
        super(text);
        setFont(Theme.arialFont(Font.BOLD, 15));
        setBorderPainted(false);
        setFocusPainted(false);
        setContentAreaFilled(false);
        // Remove the look-and-feel's own padding so the label uses the full
        // button width. Without this the text can be cut off on narrow buttons.
        setMargin(new java.awt.Insets(0, 0, 0, 0));
        setBorder(javax.swing.BorderFactory.createEmptyBorder());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);

        if(getBackground().equals(Theme.WHITE)) {
            g2.setColor(Theme.BORDER);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            g2.setColor(getBackground());
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 6, 6);
        }

        super.paintComponent(g);
    }
}
