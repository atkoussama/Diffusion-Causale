package sd;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;

public class ReceiverThread implements Runnable {

    private final Node localNode;
    private final BlockingQueue<Message> queue;

    public ReceiverThread(Node localNode, BlockingQueue<Message> queue) {
        this.localNode = localNode;
        this.queue = queue;
    }

    @Override
    public void run() {
        System.out.println("[Node " + localNode.getId() + "] ReceiverThread écoute sur port " + localNode.getPort());

        try (ServerSocket serverSocket = new ServerSocket(localNode.getPort())) {
            while (true) {
                Socket client = serverSocket.accept();
                try (BufferedReader in = new BufferedReader(
                        new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))) {
                    String line = in.readLine();
                    if (line != null) {
                        Message msg = Message.deserialize(line);
                        System.out.println("[Node " + localNode.getId() + "] Reçu brut : " + msg);
                        queue.put(msg);
                    }
                } finally {
                    client.close();
                }
            }
        } catch (IOException | InterruptedException e) {
            System.err.println("[Node " + localNode.getId() + "] Erreur ReceiverThread : " + e.getMessage());
            Thread.currentThread().interrupt();
        }
    }
}
