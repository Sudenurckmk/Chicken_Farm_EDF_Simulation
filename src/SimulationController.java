import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Simülasyonun 90 saniyelik zaman akışını yöneten ve her saniye tavukların
 * doygunluk/açlık değerlerini kaydedip arayüzü güncelleyen kontrol sınıfı.
 */
public class SimulationController {

    // Proje gereksinimine göre simülasyon süresi 90 saniyedir
    public static final int SIMULATION_DURATION_SECONDS = 90;

    private final FeederMonitor monitor;
    private final List<Chicken> chickens;
    private final List<double[]> saturationHistory = new ArrayList<>();
    private final Runnable onTickCallback;

    private ScheduledExecutorService scheduler;
    private volatile boolean finished = false;

    public SimulationController(FeederMonitor monitor, List<Chicken> chickens, Runnable onTickCallback) {
        this.monitor = monitor;
        this.chickens = chickens;
        this.onTickCallback = onTickCallback;
    }

    // 1 saniye hassasiyetle çalışan zamanlayıcıyı başlatır
    public void start() {
        recordCurrentSnapshot();
        if (onTickCallback != null) {
            onTickCallback.run();
        }

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "EDF-Sim-Clock");
            t.setDaemon(true);
            return t;
        });

        scheduler.scheduleAtFixedRate(() -> {
            if (finished) {
                return;
            }

            // Monitörde 1 saniyelik simülasyon adımını işlet
            monitor.tickOneSecond();

            // Güncel doygunluk yüzdelerini grafik geçmişine kaydet
            recordCurrentSnapshot();

            if (onTickCallback != null) {
                onTickCallback.run();
            }

            // 90. saniyeye ulaşıldığında simülasyonu sonlandır
            if (monitor.getCurrentSimSecond() >= SIMULATION_DURATION_SECONDS) {
                finished = true;
                shutdown();
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    // Tüm tavukların o anki doygunluk/açlık yüzdesini tek bir satır olarak kaydeder
    private void recordCurrentSnapshot() {
        List<Chicken> snapshot = monitor.getChickensSnapshot();
        double[] row = new double[snapshot.size()];
        for (int i = 0; i < snapshot.size(); i++) {
            row[i] = snapshot.get(i).getSaturationPercent();
        }
        synchronized (saturationHistory) {
            saturationHistory.add(row);
        }
    }

    // Grafik çizimi için geçmiş kayıtlarının thread-safe kopyasını döndürür
    public List<double[]> getSaturationHistoryCopy() {
        synchronized (saturationHistory) {
            List<double[]> copy = new ArrayList<>(saturationHistory.size());
            for (double[] r : saturationHistory) {
                copy.add(r.clone());
            }
            return copy;
        }
    }

    public boolean isFinished() {
        return finished;
    }

    public void shutdown() {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
        }
    }
}