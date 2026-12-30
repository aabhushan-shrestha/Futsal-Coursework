package futsal.view;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;

// A simple table inside a rounded card. It paints the card, the grey header
// band and the row dividers, and places the cell text and the clickable
// action links (Edit, Delete, Pay, and so on) on top.
//
// Columns are given in the design's coordinates (relative to the table's own
// left edge). When the table is stretched wider than its design width, the
// column positions spread out across the new width so the table fills the space
// (the text keeps its size). Row height and fonts never change.
public class TablePanel extends JPanel {

    // One column: its heading, where it sits, and how it looks.
    public static class Column {
        final String title;
        final int x;          // left start, or right edge when "right" is true
        final boolean right;  // true = right-aligned
        final boolean bold;   // true = draw the data in bold

        public Column(String title, int x, boolean right, boolean bold) {
            this.title = title;
            this.x = x;
            this.right = right;
            this.bold = bold;
        }
    }

    // One clickable action in a row (like "Edit").
    public static class Action {
        final String label;
        final Runnable onClick;

        public Action(String label, Runnable onClick) {
            this.label = label;
            this.onClick = onClick;
        }
    }

    // One row: a value for each column (null to leave blank) plus any actions.
    public static class Row {
        final String[] cells;
        final List<Action> actions;

        public Row(String[] cells, List<Action> actions) {
            this.cells = cells;
            this.actions = actions;
        }
    }

    private Column[] columns = new Column[0];
    private int actionsX = -1;      // where action links start; -1 means none
    private final int headerH = 42; // design sizes (scaled when used)
    private final int rowH = 47;
    private final int textPadY = 14; // from the top of a row to the text
    private String emptyMessage = "Nothing to show yet.";
    private boolean empty = false;
    private final double scale;
    private final int designWidth;
    private List<Row> rows = new ArrayList<>();

    public TablePanel(int width, int height, double scale) {
        super(null);
        this.scale = scale;
        this.designWidth = width;
        setOpaque(false);
        setBounds(0, 0, width, height);
    }

    // Whenever the table is resized (for example stretched to fill the window),
    // lay the columns out again for the new width.
    @Override
    public void setBounds(int x, int y, int w, int h) {
        boolean widthChanged = w != getWidth();
        super.setBounds(x, y, w, h);
        if (widthChanged) {
            layoutLabels();
        }
    }

    // Scales a design value for the current window size (font/height).
    private int s(int v) {
        return (int) Math.round(v * scale);
    }

    private int sf(int size) {
        return Math.max(9, s(size));
    }

    // Horizontal factor: how much wider the table is than its design width.
    private double hFactor() {
        return designWidth > 0 ? getWidth() / (double) designWidth : 1.0;
    }

    private int hx(int designX) {
        return (int) Math.round(designX * hFactor());
    }

    public void setColumns(Column[] columns) {
        this.columns = columns;
    }

    public void setActionsX(int actionsX) {
        this.actionsX = actionsX;
    }

    public void setEmptyMessage(String message) {
        this.emptyMessage = message;
    }

    public void setRows(List<Row> rows) {
        this.rows = rows;
        empty = rows.isEmpty();
        layoutLabels();
    }

    // Places all the heading, cell and link labels for the current width.
    private void layoutLabels() {
        removeAll();

        for (Column col : columns) {
            JLabel header = make(col.title, Font.BOLD, 13);
            placeByAnchor(header, hx(col.x), s(headerH) / 2 - s(8), col.right);
        }

        for (int r = 0; r < rows.size(); r++) {
            Row row = rows.get(r);
            int y = s(headerH) + r * s(rowH) + s(textPadY);

            for (int c = 0; c < columns.length; c++) {
                if (row.cells == null || c >= row.cells.length || row.cells[c] == null) {
                    continue;
                }
                Column col = columns[c];
                int style = col.bold ? Font.BOLD : Font.PLAIN;
                JLabel cell = make(row.cells[c], style, 14);
                placeByAnchor(cell, hx(col.x), y, col.right);
            }

            if (row.actions != null && actionsX >= 0) {
                int x = hx(actionsX);
                for (Action action : row.actions) {
                    LinkLabel link = new LinkLabel(action.label, action.onClick);
                    link.setFont(Theme.arialFont(Font.BOLD, sf(14)));
                    int w = widthOf(link.getFont(), action.label);
                    link.setBounds(x, y, w + 2, s(18));
                    add(link);
                    x += w + s(14); // gap before the next action
                }
            }
        }
        revalidate();
        repaint();
    }

    // Draws the card, the header band and the dividers behind the labels.
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int hH = s(headerH);
        int rH = s(rowH);

        // the rounded card: border colour first, then white just inside it
        g2.setColor(Theme.BORDER);
        g2.fillRoundRect(0, 0, w, h, 8, 8);
        g2.setColor(Theme.WHITE);
        g2.fillRoundRect(1, 1, w - 2, h - 2, 6, 6);

        // the grey header band and the line under it
        g2.setColor(Theme.PAGE);
        g2.fillRect(2, 2, w - 4, hH - 2);
        g2.setColor(Theme.BORDER);
        g2.fillRect(1, hH, w - 2, 1);

        if (empty) {
            g2.setColor(Theme.GREY_TEXT);
            g2.setFont(Theme.arialFont(Font.PLAIN, sf(14)));
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(emptyMessage);
            g2.drawString(emptyMessage, (w - tw) / 2, hH + s(40));
            return;
        }

        g2.setColor(Theme.DIVIDER);
        for (int r = 1; r < rows.size(); r++) {
            int y = hH + r * rH;
            g2.fillRect(s(12), y, w - s(24), 1);
        }
    }

    // Places a label so it starts at x (left) or ends at x (right-aligned).
    private void placeByAnchor(JLabel label, int x, int y, boolean right) {
        int w = widthOf(label.getFont(), label.getText());
        if (right) {
            label.setBounds(x - w, y, w + 2, s(18));
        } else {
            label.setBounds(x, y, w + 2, s(18));
        }
        add(label);
    }

    private JLabel make(String text, int style, int size) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.arialFont(style, sf(size)));
        label.setForeground(Theme.DARK);
        return label;
    }

    private int widthOf(Font font, String text) {
        FontMetrics fm = getFontMetrics(font);
        return fm.stringWidth(text) + 4;
    }
}
