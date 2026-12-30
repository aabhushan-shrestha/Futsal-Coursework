package futsal.view;

import java.awt.Color;
import java.awt.Font;
import javax.swing.JLabel;

// All the colours and fonts in one place, so every screen matches.
public class Theme {

    public static final Color PAGE = new Color(0xF1F2F4);     // page background
    public static final Color WHITE = new Color(0xFFFFFF);    // cards
    public static final Color BORDER = new Color(0x767B82);   // card borders
    public static final Color DARK = new Color(0x1C1F23);     // text and dark buttons
    public static final Color GREY_TEXT = new Color(0x565B62); // muted text
    public static final Color ERROR = new Color(0xB42318);    // error messages
    public static final Color DIVIDER = new Color(0xD3D6DA);  // thin dividers

    public static Font arialFont(int style, int size) {
        return new Font("Arial", style, size);
    }

    // Makes a plain label with the given style, size and colour.
    public static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", style, size));
        label.setForeground(color);
        return label;
    }
}
