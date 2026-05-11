package sd;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.Arrays;

public class ProcessorThread implements Runnable {

    private final BlockingQueue<Message> queue;
    private final int localId;
    private final LamportClock lamportClock;
    private final VectorClock vectorClock;

    private final List<Message> buffer = new ArrayList<>();

    public ProcessorThread(BlockingQueue<Message> queue,
                           int localId,
                           LamportClock lamportClock,
                           VectorClock vectorClock) {
        this.queue = queue;
        this.localId = localId;
        this.lamportClock = lamportClock;
        this.vectorClock = vectorClock;
    }

    @Override
    public void run() {
        System.out.println("[Node " + localId + "] ProcessorThread (causal) démarré.");

        try {
            while (true) {
                Message msg = queue.take();
                System.out.println("[Node " + localId + "] Enqueue dans buffer : " + msg);

                synchronized (buffer) {
                    buffer.add(msg);
                }

                tryDeliverFromBuffer();
            }
        } catch (InterruptedException e) {
            System.err.println("[Node " + localId + "] ProcessorThread interrompu.");
            Thread.currentThread().interrupt();
        }
    }

    private void tryDeliverFromBuffer() {
        boolean progress;

        do {
            progress = false;
            synchronized (buffer) {
                Iterator<Message> it = buffer.iterator();
                while (it.hasNext()) {
                    Message candidate = it.next();
                    if (canDeliver(candidate)) {
                        deliver(candidate);
                        it.remove();
                        progress = true;
                    }
                }
            }
        } while (progress);
    }

    private boolean canDeliver(Message msg) {
        int[] msgVC = msg.getVectorClock();
        if (msgVC == null) {
            return true; // pas de VC -> on ne bloque pas
        }

        int[] localVC = vectorClock.getCurrent();
        int sender = msg.getSenderId();

        if (sender < 0 || sender >= localVC.length) {
            System.err.println("[Node " + localId + "] senderId hors bornes, on délivre quand même.");
            return true;
        }

        // Règle 1 : prochain message de ce sender
        if (msgVC[sender] != localVC[sender] + 1) {
            return false;
        }

        // Règle 2 : toutes les dépendances causales déjà vues
        for (int i = 0; i < localVC.length; i++) {
            if (i == sender) continue;
            if (msgVC[i] > localVC[i]) {
                return false;
            }
        }
        return true;
    }

    private void deliver(Message msg) {
        // maj horloges
        lamportClock.receiveEvent(msg.getLamportTime());
        vectorClock.onReceive(msg.getVectorClock());

        System.out.println("[Node " + localId + "] [DELIVERED] " + msg
                + " | Lamport local=" + lamportClock.getTime()
                + " | VC local=" + Arrays.toString(vectorClock.getCurrent()));
    }
}
