package sd;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class NetworkClient {

    public void sendMessage(Node dest, Message msg) throws IOException {
        try (Socket socket = new Socket(dest.getHost(), dest.getPort());
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8),
                     true)) {
            out.println(msg.serialize());
        }
    }
}
