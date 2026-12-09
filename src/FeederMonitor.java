import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 3 kapasiteli paylaşılan yemlik kaynağı ve kesintili (preemptive) EDF zamanlayıcıyı yöneten monitör sınıfı.
 * ReentrantLock ve Condition kullanarak paylaşılan listeler ve tavuk durumları üzerinde eşzamanlılık sağlar.
 */
public class FeederMonitor {

    public static final int MAX_CAPACITY = 3;
    private static final long PREEMPT_ADVANTAGE = 3;

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition stateChanged = lock.newCondition();

    private final List<Chicken> allChickens;
    private final List<Chicken> eatingChickens = new ArrayList<>();
    private final List<Chicken> waitingChickens = new ArrayList<>();

    private int currentSimSecond = 0;

    public FeederMonitor(List<Chicken> chickens) {
        this.allChickens = chickens;
    }

    public void setCurrentSimSecond(int second) {
        lock.lock();
        try {
            this.currentSimSecond = second;
            schedule();
            stateChanged.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public void requestFeeding(Chicken chicken) {
        lock.lock();
        try {
            if (chicken.getState() == Chicken.State.OLU) {
                return;
            }
            if (!waitingChickens.contains(chicken) && !eatingChickens.contains(chicken)) {
                chicken.becomeHungry(currentSimSecond);
                waitingChickens.add(chicken);
            }
            schedule();
            stateChanged.signalAll();
        } finally {
            lock.unlock();
        }
    }

    // Her 1 simülasyon saniyesinde yeme, tokluk, açlık geri sayımı ve EDF çizelgelemesini günceller
    public void tickOneSecond() {
        lock.lock();
        try {
            currentSimSecond++;

            // 1. Yemlikte yiyen tavukların süresini ilerlet ve C süresi dolanları doyur
            List<Chicken> finishedEating = new ArrayList<>();
            for (Chicken c : eatingChickens) {
                if (c.getState() == Chicken.State.OLU) {
                    finishedEating.add(c);
                    continue;
                }
                if (c.getState() == Chicken.State.YIYOR) {
                    int nextEaten = c.getEatenSeconds() + 1;
                    int nextTotal = c.getTotalEatenInCycle() + 1;
                    c.setEatenSeconds(nextEaten);
                    c.setTotalEatenInCycle(nextTotal);

                    if (nextEaten >= c.getCDuration()) {
                        c.becomeFull();
                        finishedEating.add(c);
                    }
                }
            }
            eatingChickens.removeAll(finishedEating);

            // 2. TOK durumundaki tavukların tokluk süresini azalt; bitince ACIKTI durumuna geçir
            for (Chicken c : allChickens) {
                if (c.getState() == Chicken.State.TOK) {
                    int rem = c.getFullRemaining() - 1;
                    c.setFullRemaining(rem);
                    if (rem <= 0) {
                        c.becomeHungry(currentSimSecond);
                        if (!waitingChickens.contains(c) && !eatingChickens.contains(c)) {
                            waitingChickens.add(c);
                        }
                    }
                }
            }

            // 3. ACIKTI durumundaki tavukların ölüm eşiğini (S) azalt; sıfıra inerse OLU yap ve kalanlarla devam et
            List<Chicken> diedNow = new ArrayList<>();
            for (Chicken c : allChickens) {
                if (c.getState() == Chicken.State.ACIKTI) {
                    int rem = c.getHungerRemaining() - 1;
                    if (rem <= 0) {
                        c.becomeDead();
                        diedNow.add(c);
                    } else {
                        c.setHungerRemaining(rem);
                        c.setAbsoluteDeadline(currentSimSecond + rem);
                        if (!waitingChickens.contains(c) && !eatingChickens.contains(c)) {
                            waitingChickens.add(c);
                        }
                    }
                }
            }
            waitingChickens.removeAll(diedNow);
            eatingChickens.removeAll(diedNow);

            // 4. EDF ve kovulma (preemption) kuralına göre yemlik atamalarını yeniden hesapla
            schedule();
            stateChanged.signalAll();
        } finally {
            lock.unlock();
        }
    }

    // Bekleyenleri mutlak deadline'a göre sıralar; boş yer varsa alır, doluysa daha acil tavuk için kovma uygular
    private void schedule() {
        waitingChickens.removeIf(c -> c.getState() != Chicken.State.ACIKTI);
        eatingChickens.removeIf(c -> c.getState() != Chicken.State.YIYOR);

        waitingChickens.sort(Comparator.comparingLong(Chicken::getAbsoluteDeadline)
                .thenComparingInt(Chicken::getId));

        while (!waitingChickens.isEmpty()) {
            Chicken nextUrgent = waitingChickens.get(0);

            if (eatingChickens.size() < MAX_CAPACITY) {
                waitingChickens.remove(0);
                nextUrgent.setState(Chicken.State.YIYOR);
                eatingChickens.add(nextUrgent);
            } else {
                Chicken leastUrgentEating = eatingChickens.stream()
                        .max(Comparator.comparingLong(Chicken::getAbsoluteDeadline)
                                .thenComparingInt(Chicken::getId))
                        .orElse(null);

                if (leastUrgentEating != null
                        && nextUrgent.getAbsoluteDeadline() + PREEMPT_ADVANTAGE < leastUrgentEating.getAbsoluteDeadline()) {
                    eatingChickens.remove(leastUrgentEating);
                    leastUrgentEating.applyPartialFullnessOnPreempt();

                    waitingChickens.remove(0);
                    nextUrgent.setState(Chicken.State.YIYOR);
                    eatingChickens.add(nextUrgent);
                } else {
                    break;
                }
            }
        }
    }

    public List<Chicken> getChickensSnapshot() {
        lock.lock();
        try {
            return new ArrayList<>(allChickens);
        } finally {
            lock.unlock();
        }
    }

    public int getCurrentSimSecond() {
        lock.lock();
        try {
            return currentSimSecond;
        } finally {
            lock.unlock();
        }
    }
}