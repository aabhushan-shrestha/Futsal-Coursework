package futsal.view;

import futsal.controller.AppController;
import futsal.util.Format;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import javax.swing.JComponent;

// A small bar chart drawn by hand in Swing for the admin dashboard.
// It shows one bar per week (or per month), scaled to the biggest value.
public class BarChart extends JComponent {

    private List<AppController.Bar> data;
    private int max = 0;
    private final double scale;

    public BarChart(double scale) {
        this.scale = scale;
    }

    private int s(int v) {
        return (int) Math.round(v * scale);
    }

    private int sf(int size) {
        return Math.max(9, s(size));
    }

    public void setData(List<AppController.Bar> data) {
        this.data = data;
        this.max = 0;
        for (AppController.Bar bar : data) {
            if (bar.value > max) {
                max = bar.value;
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (data == null || data.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int n = data.size();
        int barWidth = s(56);
        int bottom = getHeight() - s(24); // leave room for the labels below
        int top = s(22);                  // leave room for the value above the bar
        int usable = bottom - top;
        int slot = getWidth() / n;

        for (int i = 0; i < n; i++) {
            AppController.Bar bar = data.get(i);
            int centre = i * slot + slot / 2;
            int x = centre - barWidth / 2;

            int barHeight = 0;
            if (max > 0 && bar.value > 0) {
                barHeight = bar.value * usable / max;
                if (barHeight < s(4)) {
                    barHeight = s(4); // keep tiny values visible
                }
            }
            int y = bottom - barHeight;

            g2.setColor(Theme.BORDER);
            g2.fillRect(x, y, barWidth, barHeight);

            // value above the bar
            g2.setColor(Theme.DARK);
            g2.setFont(Theme.arialFont(Font.BOLD, sf(13)));
            drawCentred(g2, Format.rs(bar.value), centre, y - s(6));

            // week or month label under the bar
            g2.setColor(Theme.GREY_TEXT);
            g2.setFont(Theme.arialFont(Font.PLAIN, sf(13)));
            drawCentred(g2, bar.label, centre, bottom + s(16));
        }
    }

    private void drawCentred(Graphics2D g2, String text, int centreX, int baselineY) {
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(text);
        g2.drawString(text, centreX - w / 2, baselineY);
    }
}
