package sd;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class NodeWithThreadsMain {

    /**
     * Usage :
     *   java sd.NodeWithThreadsMain <localId> <localPort> <nbNodes>
     *
     * Exemple pour 3 noeuds :
     *   # Node 0
     *   java sd.NodeWithThreadsMain 0 5000 3
     *
     *   # Node 1
     *   java sd.NodeWithThreadsMain 1 5001 3
     *
     *   # Node 2
     *   java sd.NodeWithThreadsMain 2 5002 3
     *
     * Ports doivent vérifier : localPort = basePort + localId.
     */
    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage : java sd.NodeWithThreadsMain <localId> <localPort> <nbNodes>");
            System.exit(1);
        }

        int localId = Integer.parseInt(args[0]);
        int localPort = Integer.parseInt(args[1]);
        int nbNodes = Integer.parseInt(args[2]);

        // basePort = localPort - localId  (même base pour tous les noeuds si on suit la règle)
        int basePort = localPort - localId;

        // Construire le groupe complet
        Node[] group = new Node[nbNodes];
        for (int i = 0; i < nbNodes; i++) {
            group[i] = new Node(i, "localhost", basePort + i);
        }
        Node localNode = group[localId];

        System.out.println("[Node " + localId + "] Démarrage sur port " + localNode.getPort()
                + " avec nbNodes=" + nbNodes + " (basePort=" + basePort + ")");

        // File partagée
        BlockingQueue<Message> queue = new LinkedBlockingQueue<>();

        // Horloges
        LamportClock lamportClock = new LamportClock();
        VectorClock vectorClock = new VectorClock(nbNodes, localId);

        // Receiver
        ReceiverThread receiver = new ReceiverThread(localNode, queue);
        Thread receiverThread = new Thread(receiver, "Receiver-" + localId);
        receiverThread.start();

        // Processor (multicast causal)
        ProcessorThread processor = new ProcessorThread(queue, localId, lamportClock, vectorClock);
        Thread processorThread = new Thread(processor, "Processor-" + localId);
        processorThread.start();

        // Sender (multicast au groupe)
        SenderThread sender = new SenderThread(localId, group, lamportClock, vectorClock);
        Thread senderThread = new Thread(sender, "Sender-" + localId);
        senderThread.start();

        System.out.println("[Node " + localId + "] NodeWithThreadsMain démarré (multicast causal).");
    }
}
