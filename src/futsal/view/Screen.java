package futsal.view;

import futsal.controller.AppController;
import futsal.store.StorageException;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

// The base class for every screen. It gives all the screens the same size,
// the same background, and a set of small helper methods for adding the
// pieces of the design at the exact positions from the wireframe.
//
// Positions are given in the wireframe's own page coordinates. This class
// shifts them so (10, 46) in the wireframe becomes (0, 0) on screen, because
// the grey bar at the top of the wireframe is just the window's title bar.
//
// Big background pieces (cards, tables, the sidebar) are added normally.
// Everything that sits on top of them is sent to the front, so the text and
// controls are always above the cards no matter what order they are built in.
public abstract class Screen extends JPanel {

    public static final int WIDTH = 1200;
    public static final int HEIGHT = 764;

    protected final MainFrame frame;
    protected final AppController app;

    public Screen(MainFrame frame, AppController app) {
        super(null);
        this.frame = frame;
        this.app = app;
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Theme.PAGE);
        // When the window (and so this screen) gets wider, re-apply the anchors
        // so rows spread out and tables stretch to fill the extra width.
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyAnchors(getWidth());
            }
        });
    }

    // Each screen builds its contents here. It is called fresh every time the
    // screen is shown, so the data on screen is always up to date.
    protected abstract void buildUI();

    // Called by MainFrame just before the screen is shown. Screens that keep
    // temporary choices (like the booking screen) override this to reset them.
    public void onShow() {
        rebuild();
    }

    // Clears the screen and builds it again from the current data.
    protected final void rebuild() {
        removeAll();
        anchors.clear();
        buildUI();
        sizeToContent();
        applyAnchors(getWidth() > 0 ? getWidth() : WIDTH);
        revalidate();
        repaint();
    }

    // --- Responsive anchoring ---------------------------------------------
    // Components are built at their design positions (for a 1200-wide window).
    // Screens then group them and say how each group should behave when the
    // window is wider: a "row" spreads its items evenly across the full width,
    // a "right" group sticks to the right edge, and a table stretches. The
    // component SIZES never change (except a stretched table's own width); only
    // their positions move, so buttons and text stay exactly the same size.

    private static final int SPREAD = 0;
    private static final int SHIFT = 1;    // move right by delta * factor
    private static final int STRETCH = 2;  // widen by delta
    private static final int GRID = 3;     // equal-width cards, equal gaps

    private static final class Anchor {
        int mode;
        Component[][] items;   // one array of components per item
        Rectangle[][] design;  // their positions as first built
        double factor;         // for SHIFT
    }

    private final List<Anchor> anchors = new ArrayList<>();
    private List<Component[]> currentRow;

    // Remembers which components exist right now, so we can tell which ones a
    // piece of building code adds next.
    protected Set<Component> mark() {
        return new HashSet<>(Arrays.asList(getComponents()));
    }

    private Component[] addedSince(Set<Component> before) {
        List<Component> added = new ArrayList<>();
        for (Component c : getComponents()) {
            if (!before.contains(c)) {
                added.add(c);
            }
        }
        return added.toArray(new Component[0]);
    }

    private static Rectangle[] boundsOf(Component[] cs) {
        Rectangle[] r = new Rectangle[cs.length];
        for (int i = 0; i < cs.length; i++) {
            r[i] = cs[i].getBounds();
        }
        return r;
    }

    // A row of items that should spread evenly across the window width.
    protected void beginRow() {
        currentRow = new ArrayList<>();
    }

    // Marks everything built since "mark" as the next item in the row.
    protected void item(Set<Component> mark) {
        currentRow.add(addedSince(mark));
    }

    protected void endRow() {
        endRow(SPREAD);
    }

    // Like endRow, but the cards are made equal width and share the row with
    // equal gaps (a responsive grid). Card sizes grow together to fill the
    // width; the text inside keeps its own size.
    protected void endGrid() {
        endRow(GRID);
    }

    private void endRow(int mode) {
        Anchor a = new Anchor();
        a.mode = mode;
        a.items = currentRow.toArray(new Component[0][]);
        a.design = new Rectangle[a.items.length][];
        for (int i = 0; i < a.items.length; i++) {
            a.design[i] = boundsOf(a.items[i]);
        }
        anchors.add(a);
        currentRow = null;
    }

    // Everything built since "mark" sticks to the right edge of the window.
    protected void right(Set<Component> mark) {
        shiftGroup(addedSince(mark), 1.0);
    }

    // Everything built since "mark" stays centred as the window gets wider.
    protected void center(Set<Component> mark) {
        shiftGroup(addedSince(mark), 0.5);
    }

    private void shiftGroup(Component[] cs, double factor) {
        Anchor a = new Anchor();
        a.mode = SHIFT;
        a.items = new Component[][]{cs};
        a.design = new Rectangle[][]{boundsOf(cs)};
        a.factor = factor;
        anchors.add(a);
    }

    // A single component (a table) that should widen to fill the window.
    protected void stretchWidth(Component c) {
        Anchor a = new Anchor();
        a.mode = STRETCH;
        a.items = new Component[][]{{c}};
        a.design = new Rectangle[][]{{c.getBounds()}};
        anchors.add(a);
    }

    // Repositions the anchored groups for the current window width.
    private void applyAnchors(int width) {
        int delta = Math.max(0, width - WIDTH);
        for (Anchor a : anchors) {
            if (a.mode == SPREAD) {
                int n = a.items.length;
                for (int i = 0; i < n; i++) {
                    int shift = (n <= 1) ? 0 : (int) Math.round(delta * (double) i / (n - 1));
                    moveGroup(a.items[i], a.design[i], shift);
                }
            } else if (a.mode == SHIFT) {
                moveGroup(a.items[0], a.design[0], (int) Math.round(delta * a.factor));
            } else if (a.mode == STRETCH) {
                Component c = a.items[0][0];
                Rectangle d = a.design[0][0];
                c.setBounds(d.x, d.y, d.width + delta, d.height);
            } else if (a.mode == GRID) {
                applyGrid(a, width);
            }
        }
        fillSidebarHeight();
    }

    // Lays out a row of cards as an equal grid: every card is the same width,
    // the gaps between them are equal and fixed, and the whole row fills the
    // window. Each card's contents move with it (left text stays left, right
    // text stays at the card's right edge, dividers widen with the card).
    private void applyGrid(Anchor a, int width) {
        int n = a.items.length;
        if (n == 0) {
            return;
        }
        Rectangle[] card = new Rectangle[n];
        int[] cardIdx = new int[n];
        for (int i = 0; i < n; i++) {
            cardIdx[i] = cardIndex(a.items[i], a.design[i]);
            card[i] = a.design[i][cardIdx[i]];
        }
        int regionLeft = card[0].x;
        int designRight = card[n - 1].x + card[n - 1].width;
        int gap = (n > 1) ? (card[1].x - (card[0].x + card[0].width)) : 0;
        if (gap < 0) {
            gap = 16;
        }
        int rightMargin = WIDTH - designRight;
        int regionRight = Math.max(designRight, width - rightMargin);
        int cellW = (regionRight - regionLeft - (n - 1) * gap) / n;
        if (cellW < card[0].width) {
            cellW = card[0].width; // never smaller than the design size
        }

        for (int i = 0; i < n; i++) {
            Rectangle dc = card[i];
            int newX = regionLeft + i * (cellW + gap);
            int dxLeft = newX - dc.x;
            int dCw = cellW - dc.width;
            Component[] comps = a.items[i];
            Rectangle[] des = a.design[i];
            for (int j = 0; j < comps.length; j++) {
                Rectangle d = des[j];
                if (j == cardIdx[i]) {
                    comps[j].setBounds(newX, d.y, cellW, d.height);
                } else if (isFullWidthPiece(comps[j], d, dc)) {
                    comps[j].setBounds(newX + (d.x - dc.x), d.y, d.width + dCw, d.height);
                } else if (isRightAligned(comps[j], d, dc)) {
                    comps[j].setBounds(d.x + dxLeft + dCw, d.y, d.width, d.height);
                } else {
                    comps[j].setBounds(d.x + dxLeft, d.y, d.width, d.height);
                }
            }
        }
    }

    // The card is the biggest rounded panel in the item.
    private int cardIndex(Component[] comps, Rectangle[] design) {
        int best = 0;
        int bestArea = -1;
        for (int i = 0; i < comps.length; i++) {
            if (comps[i] instanceof RoundedPanel) {
                int area = design[i].width * design[i].height;
                if (area > bestArea) {
                    bestArea = area;
                    best = i;
                }
            }
        }
        return best;
    }

    // A divider line or a wide drawing (like the bar chart) that should widen
    // together with its card.
    private boolean isFullWidthPiece(Component c, Rectangle d, Rectangle card) {
        if (d.height <= 2) {
            return true; // a divider line
        }
        return !(c instanceof JLabel) && d.width >= card.width * 0.7;
    }

    // A piece that sits at the card's right edge, so it should move to the new
    // right edge when the card widens. For a label we trust its alignment; for
    // anything else (such as a button) we go by where it sits in the card.
    private boolean isRightAligned(Component c, Rectangle d, Rectangle card) {
        if (c instanceof JLabel) {
            int a = ((JLabel) c).getHorizontalAlignment();
            return a == SwingConstants.RIGHT || a == SwingConstants.TRAILING;
        }
        return (d.x + d.width) >= (card.x + card.width) - 28;
    }

    private void moveGroup(Component[] cs, Rectangle[] design, int dx) {
        for (int i = 0; i < cs.length; i++) {
            cs[i].setBounds(design[i].x + dx, design[i].y, design[i].width, design[i].height);
        }
    }

    // Grows the screen to fit everything on it (never smaller than the design
    // size) so that long content, such as a big table, can be reached by the
    // window's scrollbars instead of being cut off. The sidebar is stretched to
    // the full height so it stays visible while scrolling.
    private void sizeToContent() {
        int maxRight = WIDTH;
        int maxBottom = HEIGHT;
        for (Component c : getComponents()) {
            maxRight = Math.max(maxRight, c.getX() + c.getWidth());
            maxBottom = Math.max(maxBottom, c.getY() + c.getHeight());
        }
        maxBottom += 20; // a little breathing room at the bottom
        setPreferredSize(new Dimension(maxRight, maxBottom));
    }

    // Makes the sidebar as tall as the whole screen, so it never cuts off part
    // way down when the window is taller than the content.
    private void fillSidebarHeight() {
        int h = Math.max(getHeight(), getPreferredSize().height);
        for (Component c : getComponents()) {
            if (c instanceof Sidebar) {
                c.setBounds(c.getX(), c.getY(), c.getWidth(), h);
            }
        }
    }

    // "1 booking" / "3 bookings" — adds an s unless there is exactly one.
    protected static String plural(int count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }

    // --- Coordinate conversion --------------------------------------------
    // Every screen is designed on a 1200x764 canvas. The window can be resized,
    // so these turn a design position, size or font into the real one for the
    // current scale, letting the whole screen zoom in and out as one.

    // How much bigger or smaller than the design the window currently is.
    protected double scale() {
        return frame.getScale();
    }

    protected int rx(int pageX) {
        return (int) Math.round((pageX - 10) * scale());
    }

    protected int ry(int pageY) {
        return (int) Math.round((pageY - 46) * scale());
    }

    // Scales a width or height.
    protected int sv(int value) {
        return (int) Math.round(value * scale());
    }

    // Scales a font size, but never below a readable minimum.
    protected int sf(int size) {
        return Math.max(9, (int) Math.round(size * scale()));
    }

    // Sends a component to the front so it sits above the cards.
    protected void front(JComponent c) {
        add(c);
        setComponentZOrder(c, 0);
    }

    // --- Background pieces --------------------------------------------------

    // A white rounded card.
    protected RoundedPanel card(int px, int py, int w, int h) {
        RoundedPanel panel = new RoundedPanel();
        panel.setBackground(Theme.WHITE);
        panel.setBounds(rx(px), ry(py), sv(w), sv(h));
        add(panel); // stays behind the front pieces
        return panel;
    }

    // A white card with a red outline, used for the "needs attention" banner.
    protected void errorBanner(int px, int py, int w, int h, String message) {
        RoundedPanel panel = new RoundedPanel();
        panel.setBackground(Theme.WHITE);
        panel.setBorderColor(Theme.ERROR);
        panel.setBounds(rx(px), ry(py), sv(w), sv(h));
        add(panel);
        // the message sits on top of the banner
        label(message, px + 18, py + 15, w - 36, 17, Font.BOLD, 14, Theme.ERROR, SwingConstants.LEFT);
    }

    protected TablePanel table(int px, int py, int w, int h) {
        TablePanel t = new TablePanel(sv(w), sv(h), scale());
        t.setBounds(rx(px), ry(py), sv(w), sv(h));
        add(t);
        return t;
    }

    protected void sidebar(String activeLabel) {
        add(new Sidebar(frame, app, activeLabel));
    }

    // --- Text (all sent to the front) --------------------------------------

    protected JLabel label(String text, int px, int py, int w, int h,
                           int style, int size, Color color, int align) {
        JLabel l = new JLabel(text, align);
        l.setFont(Theme.arialFont(style, sf(size)));
        l.setForeground(color);
        l.setBounds(rx(px), ry(py), sv(w), sv(h));
        front(l);
        return l;
    }

    // The big page heading (like "Courts").
    protected JLabel title(String text, int px, int py, int w) {
        return label(text, px, py, w, 31, Font.BOLD, 26, Theme.DARK, SwingConstants.LEFT);
    }

    // A section heading inside a card (like "Add a court").
    protected JLabel heading(String text, int px, int py, int w) {
        return label(text, px, py, w, 20, Font.BOLD, 16, Theme.DARK, SwingConstants.LEFT);
    }

    // A bold field label or row label.
    protected JLabel bold(String text, int px, int py, int w) {
        return label(text, px, py, w, 17, Font.BOLD, 14, Theme.DARK, SwingConstants.LEFT);
    }

    // Ordinary body text.
    protected JLabel body(String text, int px, int py, int w) {
        return label(text, px, py, w, 17, Font.PLAIN, 14, Theme.DARK, SwingConstants.LEFT);
    }

    // Small muted helper text.
    protected JLabel muted(String text, int px, int py, int w) {
        return label(text, px, py, w, 16, Font.PLAIN, 13, Theme.GREY_TEXT, SwingConstants.LEFT);
    }

    // A red error message under a field.
    protected JLabel error(String text, int px, int py, int w) {
        return label(text, px, py, w, 16, Font.BOLD, 13, Theme.ERROR, SwingConstants.LEFT);
    }

    // --- A reusable summary card with a heading, big value and note --------
    protected void statCard(int px, int py, int w, int h, String heading, String value, String note) {
        card(px, py, w, h);
        muted(heading, px + 17, py + 18, w - 34);
        label(value, px + 17, py + 41, w - 34, 31, Font.BOLD, 26, Theme.DARK, SwingConstants.LEFT);
        muted(note, px + 17, py + 80, w - 34);
    }

    // --- Dividers ----------------------------------------------------------
    protected void divider(int px, int py, int w) {
        JPanel line = new JPanel();
        line.setBackground(Theme.DIVIDER);
        line.setBounds(rx(px), ry(py), sv(w), Math.max(1, sv(1)));
        front(line);
    }

    // --- Buttons -----------------------------------------------------------
    protected RoundedButton button(String text, int px, int py, int w, int h,
                                   boolean dark, ActionListener onClick) {
        RoundedButton b = new RoundedButton(text);
        b.setFont(Theme.arialFont(Font.BOLD, sf(15)));
        b.setBackground(dark ? Theme.DARK : Theme.WHITE);
        b.setForeground(dark ? Theme.WHITE : Theme.DARK);
        b.setBounds(rx(px), ry(py), sv(w), sv(h));
        if (onClick != null) {
            b.addActionListener(onClick);
        }
        front(b);
        return b;
    }

    // Outlines a field's box in red (used when a field fails a check).
    protected void markInvalid(Component field) {
        if (field != null && field.getParent() instanceof RoundedPanel box) {
            box.setBorderColor(Theme.ERROR);
            box.repaint();
        }
    }

    // Puts a field's box outline back to the normal colour.
    protected void markValid(Component field) {
        if (field != null && field.getParent() instanceof RoundedPanel box) {
            box.setBorderColor(Theme.BORDER);
            box.repaint();
        }
    }

    // --- Inputs ------------------------------------------------------------

    private RoundedPanel inputBox(int px, int py, int w, int h) {
        RoundedPanel box = new RoundedPanel();
        box.setBackground(Theme.WHITE);
        box.setBounds(rx(px), ry(py), sv(w), sv(h));
        front(box); // boxes sit on top of their card
        return box;
    }

    protected JTextField field(int px, int py, int w, int h) {
        RoundedPanel box = inputBox(px, py, w, h);
        JTextField tf = new JTextField();
        tf.setBounds(sv(10), sv(2), sv(w - 20), sv(h - 4));
        tf.setFont(Theme.arialFont(Font.PLAIN, sf(15)));
        tf.setBorder(null);
        tf.setOpaque(false);
        box.add(tf);
        return tf;
    }

    protected JPasswordField password(int px, int py, int w, int h) {
        RoundedPanel box = inputBox(px, py, w, h);
        JPasswordField pf = new JPasswordField();
        pf.setBounds(sv(10), sv(2), sv(w - 20), sv(h - 4));
        pf.setFont(Theme.arialFont(Font.PLAIN, sf(15)));
        pf.setBorder(null);
        pf.setOpaque(false);
        box.add(pf);
        return pf;
    }

    protected JTextArea area(int px, int py, int w, int h) {
        RoundedPanel box = inputBox(px, py, w, h);
        JTextArea ta = new JTextArea();
        ta.setBounds(sv(8), sv(6), sv(w - 16), sv(h - 12));
        ta.setFont(Theme.arialFont(Font.PLAIN, sf(15)));
        ta.setBorder(null);
        ta.setOpaque(false);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        box.add(ta);
        return ta;
    }

    // --- Saving with the "try again" message -------------------------------

    // A piece of work that saves records and may fail.
    protected interface Saver {
        void run() throws StorageException;
    }

    // Runs a save. If it fails, shows the "could not save" message and lets the
    // user try again. Returns true once it is saved, false if they give up.
    protected boolean saveWithRetry(Saver action) {
        while (true) {
            try {
                action.run();
                return true;
            } catch (StorageException e) {
                boolean tryAgain = Dialogs.retry(this, "Could not save",
                        "The records file could not be written. Check that it is not "
                                + "open in another program, then try again.");
                if (!tryAgain) {
                    return false;
                }
            }
        }
    }

    protected JComboBox<String> combo(int px, int py, int w, int h, String[] items) {
        RoundedPanel box = inputBox(px, py, w, h);
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setBounds(sv(6), sv(3), sv(w - 12), sv(h - 6));
        cb.setFont(Theme.arialFont(Font.PLAIN, sf(15)));
        cb.setBackground(Theme.WHITE);
        box.add(cb);
        return cb;
    }
}
