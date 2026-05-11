package sd;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class SenderThread implements Runnable {

    private final int localId;
    private final Node[] group;
    private final LamportClock lamportClock;
    private final VectorClock vectorClock;
    private final NetworkClient client = new NetworkClient();

    public SenderThread(int localId,
                        Node[] group,
                        LamportClock lamportClock,
                        VectorClock vectorClock) {
        this.localId = localId;
        this.group = group;
        this.lamportClock = lamportClock;
        this.vectorClock = vectorClock;
    }

    @Override
    public void run() {
        System.out.println("[Node " + localId + "] SenderThread démarré. Tapez un message puis Entrée.");

        try (BufferedReader br = new BufferedReader(new InputStreamReader(System.in))) {
            while (true) {
                String line = br.readLine();
                if (line == null) break;
                line = line.trim();
                if (line.isEmpty()) continue;

                broadcast(line);
            }
        } catch (IOException e) {
            System.err.println("[Node " + localId + "] Erreur SenderThread : " + e.getMessage());
        }
    }

    /** Multicast logique : envoie à tous les noeuds du groupe sauf soi. */
    private void broadcast(String payload) {
        synchronized (lamportClock) {
            lamportClock.sendEvent();
        }
        int lamportTime = lamportClock.getTime();
        int[] vcSnapshot = vectorClock.beforeSend();

        for (Node dest : group) {
            if (dest.getId() == localId) {
                // On peut aussi choisir de s'envoyer à soi-même en passant par queue,
                // mais ici on laisse seulement ReceiverThread pour les messages externes.
                continue;
            }
            try {
                Message msg = new Message(localId, payload, lamportTime, vcSnapshot);
                client.sendMessage(dest, msg);
                System.out.println("[Node " + localId + "] Broadcast vers " + dest + " : " + msg);
            } catch (IOException e) {
                System.err.println("[Node " + localId + "] Erreur d'envoi vers " + dest + " : " + e.getMessage());
            }
        }
    }
}
