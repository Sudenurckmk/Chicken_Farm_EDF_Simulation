/**
 * Simülasyondaki her bir tavuğu ve gerçek zamanlı durumunu temsil eder.
 * C: Tam doyma süresi, T: Tam tok kalma süresi, S: Açlık dayanma / ölüm eşiği (deadline).
 */
public class Chicken {

    // Tavuğun simülasyon boyunca geçebileceği yaşam döngüsü durumları
    public enum State {
        TOK,
        ACIKTI,
        YIYOR,
        OLU
    }

    private final int id;
    private final int cDuration;
    private final int tDuration;
    private final int sDuration;

    private State state;
    private int eatenSeconds;
    private int totalEatenInCycle;
    private int fullRemaining;
    private int hungerRemaining;
    private long absoluteDeadline;
    private double entrySaturation = 100.0;

    public Chicken(int id, int cDuration, int tDuration, int sDuration) {
        this.id = id;
        this.cDuration = Math.max(1, cDuration);
        this.tDuration = Math.max(1, tDuration);
        this.sDuration = Math.max(1, sDuration);

        // Tavuk başlangıçta tam tok kabul edilir
        this.state = State.TOK;
        this.fullRemaining = this.tDuration;
        this.hungerRemaining = this.sDuration;
        this.eatenSeconds = 0;
        this.totalEatenInCycle = 0;
        this.absoluteDeadline = Long.MAX_VALUE;
    }

    public int getId() {
        return id;
    }

    public int getCDuration() {
        return cDuration;
    }

    public int getTDuration() {
        return tDuration;
    }

    public int getSDuration() {
        return sDuration;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        // Ölen tavuk başka bir duruma geri dönemez
        if (this.state == State.OLU) {
            return;
        }
        // Yemliğe yeni girildiğinde o anki doygunluk seviyesi referans alınır
        if (state == State.YIYOR && this.state != State.YIYOR) {
            this.entrySaturation = getSaturationPercent();
        }
        this.state = state;
    }

    public int getEatenSeconds() {
        return eatenSeconds;
    }

    public void setEatenSeconds(int eatenSeconds) {
        this.eatenSeconds = eatenSeconds;
    }

    public int getTotalEatenInCycle() {
        return totalEatenInCycle;
    }

    public void setTotalEatenInCycle(int totalEatenInCycle) {
        this.totalEatenInCycle = totalEatenInCycle;
    }

    public int getFullRemaining() {
        return fullRemaining;
    }

    public void setFullRemaining(int fullRemaining) {
        this.fullRemaining = Math.max(0, fullRemaining);
    }

    public int getHungerRemaining() {
        return hungerRemaining;
    }

    public void setHungerRemaining(int hungerRemaining) {
        this.hungerRemaining = Math.max(0, hungerRemaining);
    }

    public long getAbsoluteDeadline() {
        return absoluteDeadline;
    }

    public void setAbsoluteDeadline(long absoluteDeadline) {
        this.absoluteDeadline = absoluteDeadline;
    }

    // Tokluk süresi biten tavuğu ACIKTI durumuna geçirir ve mutlak deadline belirler
    public void becomeHungry(int currentSimSecond) {
        if (this.state == State.OLU) {
            return;
        }
        this.state = State.ACIKTI;
        this.hungerRemaining = this.sDuration;
        this.absoluteDeadline = currentSimSecond + this.sDuration;
        this.eatenSeconds = 0;
        this.totalEatenInCycle = 0;
    }

    // Yemlikten kovulan (preempt edilen) tavuğa yediği süre oranında kısmi tokluk (T_yeni) verir
    public void applyPartialFullnessOnPreempt() {
        if (this.state == State.OLU) {
            return;
        }
        double ratio = (double) totalEatenInCycle / (double) cDuration;
        if (ratio > 1.0) {
            ratio = 1.0;
        }
        int tYeni = (int) Math.round(tDuration * ratio);
        if (tYeni < 2 && totalEatenInCycle > 0) {
            tYeni = 2;
        }
        this.fullRemaining = tYeni;
        this.hungerRemaining = sDuration;
        this.absoluteDeadline = Long.MAX_VALUE;
        this.eatenSeconds = 0;
        this.totalEatenInCycle = 0;
        this.state = State.TOK;
    }

    // C süresi boyunca yemlikte kalarak tam doyan tavuğu TOK durumuna geçirir
    public void becomeFull() {
        if (this.state == State.OLU) {
            return;
        }
        this.fullRemaining = tDuration;
        this.hungerRemaining = sDuration;
        this.absoluteDeadline = Long.MAX_VALUE;
        this.eatenSeconds = 0;
        this.totalEatenInCycle = 0;
        this.state = State.TOK;
    }

    // Açlık süresi (S) sıfıra indiğinde tavuğu OLU durumuna geçirir
    public void becomeDead() {
        this.state = State.OLU;
        this.hungerRemaining = 0;
        this.fullRemaining = 0;
        this.eatenSeconds = 0;
        this.absoluteDeadline = Long.MAX_VALUE;
    }

    // Grafik için tavuğun -100% (ölü/tam aç) ile +100% (tam tok) arasındaki doygunluk yüzdesini hesaplar
    public double getSaturationPercent() {
        if (state == State.OLU) {
            return -100.0;
        }
        if (state == State.YIYOR) {
            double eatRatio = Math.min(1.0, (double) eatenSeconds / (double) cDuration);
            return entrySaturation + (100.0 - entrySaturation) * eatRatio;
        }
        if (state == State.TOK) {
            double fullRatio = (double) fullRemaining / (double) tDuration;
            return Math.max(0.0, Math.min(100.0, fullRatio * 100.0));
        }
        double hungerLostRatio = 1.0 - ((double) hungerRemaining / (double) sDuration);
        return -Math.max(0.0, Math.min(100.0, hungerLostRatio * 100.0));
    }
}