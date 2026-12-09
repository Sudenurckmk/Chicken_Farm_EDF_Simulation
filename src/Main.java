import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;

/**
 * Uygulamanın giriş noktası: 10 tavuğu, paylaşılan yemlik monitörünü,
 * arayüz penceresini ve zaman kontrolcüsünü oluşturup başlatır.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            List<Chicken> chickens = createDefaultChickens();
            FeederMonitor monitor = new FeederMonitor(chickens);
            SimulationFrame frame = new SimulationFrame(chickens.size());

            SimulationController[] controllerRef = new SimulationController[1];
            SimulationController controller = new SimulationController(
                    monitor,
                    chickens,
                    () -> {
                        SimulationController ctrl = controllerRef[0];
                        List<double[]> history = (ctrl != null) ? ctrl.getSaturationHistoryCopy() : List.of();
                        frame.updateUIState(
                                monitor.getCurrentSimSecond(),
                                monitor.getChickensSnapshot(),
                                history
                        );
                    }
            );
            controllerRef[0] = controller;

            frame.setVisible(true);
            controller.start();
        });
    }

    // Ödev dokümanındaki zorlu (Challenging) veri seti parametreleri (C, T, S)
    private static List<Chicken> createDefaultChickens() {
        List<Chicken> list = new ArrayList<>();
        list.add(new Chicken(0, 15, 20, 25));
        list.add(new Chicken(1, 4, 15, 6));
        list.add(new Chicken(2, 12, 25, 22));
        list.add(new Chicken(3, 5, 12, 7));
        list.add(new Chicken(4, 15, 30, 28));
        list.add(new Chicken(5, 6, 18, 8));
        list.add(new Chicken(6, 10, 22, 15));
        list.add(new Chicken(7, 3, 10, 4));
        list.add(new Chicken(8, 14, 28, 24));
        list.add(new Chicken(9, 7, 19, 10));
        return list;
    }
}