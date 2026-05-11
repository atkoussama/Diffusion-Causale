package sd;

import java.util.Arrays;

public class VectorClock {

    private final int[] clock;
    private final int localId;

    public VectorClock(int nbNodes, int localId) {
        this.clock = new int[nbNodes];
        this.localId = localId;
    }

    public synchronized int[] getCurrent() {
        return clock.clone();
    }

    /** Appelé avant l'envoi : incrémente la composante locale et renvoie un snapshot. */
    public synchronized int[] beforeSend() {
        clock[localId]++;
        return clock.clone();
    }

    /** Appelé à la réception : fusion max, MAIS PAS d'incrément local ici. */
    public synchronized void onReceive(int[] other) {
        if (other == null) return;
        int len = Math.min(clock.length, other.length);
        for (int i = 0; i < len; i++) {
            clock[i] = Math.max(clock[i], other[i]);
        }
    }

    @Override
    public synchronized String toString() {
        return Arrays.toString(clock);
    }
}
