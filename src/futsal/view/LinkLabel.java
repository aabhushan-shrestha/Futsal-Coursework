package futsal.view;

import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JLabel;

// A bold, underlined piece of text that acts like a link, used for the
// row actions in tables (Edit, Delete, Pay, Confirm and so on).
public class LinkLabel extends JLabel {

    public LinkLabel(String text, Runnable onClick) {
        super(text);
        // bold + underline, matching the wireframe action style
        Font base = Theme.arialFont(Font.BOLD, 14);
        java.util.Map<java.awt.font.TextAttribute, Object> attrs = new java.util.HashMap<>();
        attrs.put(java.awt.font.TextAttribute.UNDERLINE, java.awt.font.TextAttribute.UNDERLINE_ON);
        setFont(base.deriveFont(attrs));
        setForeground(Theme.DARK);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isEnabled() && onClick != null) {
                    onClick.run();
                }
            }
        });
    }
}
