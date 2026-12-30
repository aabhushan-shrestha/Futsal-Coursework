package futsal.view;

import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

// The small pop-up messages, styled to match the wireframe: a white card with
// a grey title bar, a short message, and one or two buttons.
public final class Dialogs {

    private Dialogs() {
        // utility class
    }

    // Two buttons. Returns true if the user pressed the right-hand (dark) one.
    public static boolean confirm(Component owner, String title, String message,
                                  String leftLabel, String rightLabel) {
        return show(owner, title, message, leftLabel, rightLabel) == 1;
    }

    // One dark OK button.
    public static void info(Component owner, String title, String message, String okLabel) {
        show(owner, title, message, null, okLabel);
    }

    // The "could not save" message: Cancel or Try again. True means try again.
    public static boolean retry(Component owner, String title, String message) {
        return show(owner, title, message, "Cancel", "Try again") == 1;
    }

    // Builds and shows the modal dialog. Returns 1 for the right button,
    // 0 for the left button (or if the window is closed).
    private static int show(Component owner, String title, String message,
                            String leftLabel, String rightLabel) {
        Window parent = owner == null ? null : SwingUtilities.getWindowAncestor(owner);
        final JDialog dialog = new JDialog(parent, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);

        final int[] result = {0};

        JPanel card = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(Theme.BORDER);
                g2.fillRoundRect(0, 0, w, h, 8, 8);
                g2.setColor(Theme.WHITE);
                g2.fillRoundRect(1, 1, w - 2, h - 2, 6, 6);
                // grey title bar
                g2.setColor(Theme.DIVIDER);
                g2.fillRect(2, 2, w - 4, 40);
                g2.setColor(Theme.BORDER);
                g2.fillRect(1, 42, w - 2, 1);
            }
        };
        card.setPreferredSize(new java.awt.Dimension(460, 187));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.arialFont(Font.BOLD, 14));
        titleLabel.setForeground(Theme.DARK);
        titleLabel.setBounds(17, 12, 420, 17);
        card.add(titleLabel);

        JLabel messageLabel = new JLabel("<html>" + message + "</html>");
        messageLabel.setFont(Theme.arialFont(Font.PLAIN, 15));
        messageLabel.setForeground(Theme.DARK);
        messageLabel.setBounds(17, 55, 426, 55);
        card.add(messageLabel);

        // Buttons along the bottom, lined up to the right edge of the card.
        int buttonY = 122;
        int rightEdge = 460 - 16;

        RoundedButton right = new RoundedButton(rightLabel);
        right.setBackground(Theme.DARK);
        right.setForeground(Theme.WHITE);
        int rightW = textWidth(right, rightLabel) + 40;
        right.addActionListener(e -> {
            result[0] = 1;
            dialog.dispose();
        });

        if (leftLabel == null) {
            // single button, centred
            right.setBounds((460 - rightW) / 2, buttonY, rightW, 44);
            card.add(right);
        } else {
            RoundedButton left = new RoundedButton(leftLabel);
            left.setBackground(Theme.WHITE);
            left.setForeground(Theme.DARK);
            int leftW = textWidth(left, leftLabel) + 40;
            left.addActionListener(e -> {
                result[0] = 0;
                dialog.dispose();
            });
            right.setBounds(rightEdge - rightW, buttonY, rightW, 44);
            left.setBounds(rightEdge - rightW - 12 - leftW, buttonY, leftW, 44);
            card.add(left);
            card.add(right);
        }

        dialog.setContentPane(card);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true); // blocks here until a button closes it
        return result[0];
    }

    // Measures a button's text so we can size the button to fit.
    private static int textWidth(RoundedButton b, String text) {
        return b.getFontMetrics(Theme.arialFont(Font.BOLD, 15)).stringWidth(text);
    }
}
