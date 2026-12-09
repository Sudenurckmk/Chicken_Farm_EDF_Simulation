import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;

/**
 * Simülasyonun ana Swing arayüz penceresi: üstte simülasyon süresi ve ölü tavuk sayacını,
 * ortada 10 tavuğun durum/süre kartlarını, sağda ise 90 saniyelik doygunluk grafiğini gösterir.
 */
public class SimulationFrame extends JFrame {

    private final List<ChickenCard> cards = new ArrayList<>();
    private final JLabel statusLabel = new JLabel("Süre: 0 / 90 sn | Ölü Tavuk: 0");
    private final SaturationChartPanel chartPanel = new SaturationChartPanel();

    public SimulationFrame(int chickenCount) {
        setTitle("EDF Yemlik Monitörü - Tavuk Çiftliği Simülasyonu");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 760);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        // Üst durum çubuğu: geçen süre ve toplam ölü tavuk sayısı
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        topBar.add(statusLabel, BorderLayout.WEST);
        add(topBar, BorderLayout.NORTH);

        // Orta grid: 10 tavuk için 5 satır x 2 sütun kart yerleşimi
        JPanel gridPanel = new JPanel(new GridLayout(5, 2, 8, 8));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));

        // Sol sütun: Tavuk 0..4, Sağ sütun: Tavuk 5..9
        int half = chickenCount / 2;
        for (int row = 0; row < half; row++) {
            ChickenCard leftCard = new ChickenCard(row);
            cards.add(leftCard);
            gridPanel.add(leftCard);

            int rightIdx = row + half;
            if (rightIdx < chickenCount) {
                ChickenCard rightCard = new ChickenCard(rightIdx);
                cards.add(rightCard);
                gridPanel.add(rightCard);
            }
        }

        // Sağ panel: -100% ile +100% arası doygunluk/açlık zaman grafiği
        chartPanel.setPreferredSize(new Dimension(520, 0));
        chartPanel.setBorder(BorderFactory.createTitledBorder("Doygunluk / Açlık Grafiği (-100% .. +100%)"));

        add(gridPanel, BorderLayout.CENTER);
        add(chartPanel, BorderLayout.EAST);
    }

    // Simülasyon adımından gelen güncel verileri Swing olay iş parçacığında ekrana yansıtır
    public void updateUIState(int currentSecond, List<Chicken> chickens, List<double[]> history) {
        SwingUtilities.invokeLater(() -> {
            int deadCount = 0;
            for (Chicken c : chickens) {
                if (c.getState() == Chicken.State.OLU) {
                    deadCount++;
                }
            }
            statusLabel.setText("Süre: " + currentSecond + " / "
                    + SimulationController.SIMULATION_DURATION_SECONDS + " sn | Ölü Tavuk: " + deadCount);

            for (Chicken c : chickens) {
                if (c.getId() >= 0 && c.getId() < cards.size()) {
                    cards.get(c.getId()).updateFromChicken(c);
                }
            }

            chartPanel.setHistory(history);
        });
    }

    // Tek bir tavuğun durumunu, mutlak deadline'ını ve C/T/S çubuklarını gösteren kart bileşeni
    private static class ChickenCard extends JPanel {
        private final int chickenId;
        private final JLabel titleLabel = new JLabel();
        private final JLabel stateLabel = new JLabel();

        private final JProgressBar eatBar = new JProgressBar(0, 100);
        private final JProgressBar fullBar = new JProgressBar(0, 100);
        private final JProgressBar hungerBar = new JProgressBar(0, 100);

        ChickenCard(int id) {
            this.chickenId = id;
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(180, 185, 190), 1),
                    BorderFactory.createEmptyBorder(5, 8, 5, 8)
            ));

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            titleLabel.setText("Tavuk " + id);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
            stateLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
            header.add(titleLabel, BorderLayout.WEST);
            header.add(stateLabel, BorderLayout.EAST);

            eatBar.setStringPainted(true);
            eatBar.setForeground(new Color(34, 197, 94));

            fullBar.setStringPainted(true);
            fullBar.setForeground(new Color(59, 130, 246));

            hungerBar.setStringPainted(true);
            hungerBar.setForeground(new Color(239, 68, 68));

            add(header);
            add(new JLabel("Yeme Süresi (C)"));
            add(eatBar);
            add(new JLabel("Tokluk Süresi (T)"));
            add(fullBar);
            add(new JLabel("Açlık Deadline (S)"));
            add(hungerBar);
        }

        // Tavuğun mevcut durumuna göre kart rengini ve ilerleme çubuklarını günceller
        void updateFromChicken(Chicken c) {
            Color bg;
            String stateText;
            switch (c.getState()) {
                case YIYOR:
                    bg = new Color(210, 248, 215);
                    stateText = "Durum: YİYOR (DL:" + c.getAbsoluteDeadline() + ")";
                    break;
                case ACIKTI:
                    bg = new Color(255, 232, 204);
                    stateText = "Durum: ACIKTI (DL:" + c.getAbsoluteDeadline() + ")";
                    break;
                case OLU:
                    bg = new Color(254, 202, 202);
                    stateText = "Durum: ÖLÜ";
                    break;
                case TOK:
                default:
                    bg = new Color(238, 244, 250);
                    stateText = "Durum: TOK";
                    break;
            }

            setBackground(bg);
            stateLabel.setText(stateText);

            int eatPct = (int) Math.round((c.getEatenSeconds() / (double) c.getCDuration()) * 100.0);
            eatBar.setValue(Math.max(0, Math.min(100, eatPct)));
            eatBar.setString(c.getEatenSeconds() + " / " + c.getCDuration() + " sn");

            int fullPct = (c.getState() == Chicken.State.TOK)
                    ? (int) Math.round((c.getFullRemaining() / (double) c.getTDuration()) * 100.0)
                    : 0;
            fullBar.setValue(Math.max(0, Math.min(100, fullPct)));
            fullBar.setString(c.getFullRemaining() + " / " + c.getTDuration() + " sn");

            int hungerPct = (c.getState() == Chicken.State.ACIKTI)
                    ? (int) Math.round((c.getHungerRemaining() / (double) c.getSDuration()) * 100.0)
                    : 0;
            hungerBar.setValue(Math.max(0, Math.min(100, hungerPct)));
            hungerBar.setString(c.getHungerRemaining() + " / " + c.getSDuration() + " sn");
        }
    }
}