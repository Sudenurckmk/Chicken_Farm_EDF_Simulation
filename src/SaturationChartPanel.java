import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import javax.swing.JPanel;

/**
 * 0-90 saniye aralığında tüm tavukların doygunluk (+100%) ve açlık/ölüm (-100%)
 * eğilimlerini ayrı renklerle çizen grafik paneli.
 */
public class SaturationChartPanel extends JPanel {

    // Her tavuk için ayırt edici çizgi renkleri
    private static final Color[] CHICKEN_COLORS = {
        new Color(220, 38, 38),
        new Color(37, 99, 235),
        new Color(22, 163, 74),
        new Color(217, 119, 6),
        new Color(147, 51, 234),
        new Color(8, 145, 178),
        new Color(219, 39, 119),
        new Color(101, 163, 13),
        new Color(79, 70, 229),
        new Color(13, 148, 136)
    };

    private List<double[]> history;

    public SaturationChartPanel() {
        setBackground(Color.WHITE);
    }

    public void setHistory(List<double[]> history) {
        this.history = history;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        // Eksen ve gösterge (legend) için kenar boşlukları
        int leftMargin = 58;
        int rightMargin = 105;
        int topMargin = 28;
        int bottomMargin = 44;

        int plotWidth = Math.max(100, width - leftMargin - rightMargin);
        int plotHeight = Math.max(100, height - topMargin - bottomMargin);
        int zeroY = topMargin + plotHeight / 2;

        // Grafik çizim alanı arka planı ve çerçevesi
        g2.setColor(new Color(246, 247, 249));
        g2.fillRect(leftMargin, topMargin, plotWidth, plotHeight);

        g2.setColor(new Color(205, 210, 215));
        g2.drawRect(leftMargin, topMargin, plotWidth, plotHeight);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();

        // Dikey eksen (+100% .. -100%) yatay kılavuz çizgileri ve etiketleri
        int[] yTicks = {100, 50, 0, -50, -100};
        for (int tick : yTicks) {
            int y = zeroY - (int) Math.round((tick / 100.0) * (plotHeight / 2.0));
            if (tick == 0) {
                g2.setColor(new Color(150, 155, 160));
                g2.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{4, 4}, 0));
            } else {
                g2.setColor(new Color(228, 231, 235));
                g2.setStroke(new BasicStroke(1.0f));
            }
            g2.drawLine(leftMargin, y, leftMargin + plotWidth, y);

            String label = (tick > 0 ? "+" : "") + tick + "%";
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(label, leftMargin - fm.stringWidth(label) - 6, y + fm.getAscent() / 2 - 2);
        }

        // Yatay zaman ekseni (0 sn .. 90 sn, 15 saniye aralıklarla)
        g2.setStroke(new BasicStroke(1.0f));
        int maxSeconds = SimulationController.SIMULATION_DURATION_SECONDS;
        int step = 15;

        for (int s = 0; s <= maxSeconds; s += step) {
            int x = leftMargin + (int) Math.round((s / (double) maxSeconds) * plotWidth);
            g2.setColor(new Color(228, 231, 235));
            g2.drawLine(x, topMargin, x, topMargin + plotHeight);

            String sLabel = s + " sn";
            int labelX = x - fm.stringWidth(sLabel) / 2;
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(sLabel, labelX, topMargin + plotHeight + 16);
        }

        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(Color.BLACK);
        g2.drawString("Zaman (sn)", leftMargin + plotWidth / 2 - 30, height - 6);

        // Kaydedilen her saniye için her tavuğun doygunluk eğrisini çiz
        if (history != null && history.size() > 1) {
            int chickenCount = history.get(0).length;
            g2.setStroke(new BasicStroke(1.6f));

            for (int c = 0; c < chickenCount; c++) {
                g2.setColor(CHICKEN_COLORS[c % CHICKEN_COLORS.length]);
                int prevX = -1;
                int prevY = -1;

                int limit = Math.min(history.size(), maxSeconds + 1);
                for (int t = 0; t < limit; t++) {
                    double val = Math.max(-100.0, Math.min(100.0, history.get(t)[c]));
                    int x = leftMargin + (int) Math.round((t / (double) maxSeconds) * plotWidth);
                    int y = zeroY - (int) Math.round((val / 100.0) * (plotHeight / 2.0));

                    if (prevX != -1) {
                        g2.drawLine(prevX, prevY, x, y);
                    }
                    prevX = x;
                    prevY = y;
                }
            }
        }

        // Sağ tarafta Tavuk 0..9 renk göstergesi (legend)
        int legendX = leftMargin + plotWidth + 12;
        int legendY = topMargin + 12;
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int i = 0; i < 10; i++) {
            int itemY = legendY + i * 20;
            g2.setColor(CHICKEN_COLORS[i % CHICKEN_COLORS.length]);
            g2.fillRect(legendX, itemY - 8, 12, 3);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString("Tavuk " + i, legendX + 16, itemY - 3);
        }

        g2.dispose();
    }
}