package sd;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class WebNodeMain {

    // ====== Modèle message UI ======
    static class UiMsg {
        final String dir;    // "in" or "out"
        final String sender; // "Moi" or "Nœud X"
        final String text;

        UiMsg(String dir, String sender, String text) {
            this.dir = dir;
            this.sender = sender;
            this.text = text;
        }
    }

    // Stockage messages affichés
    private static final List<UiMsg> uiMessages = Collections.synchronizedList(new ArrayList<>());

    // ====== HTML/CSS/JS (UI chat style WhatsApp) ======
    private static final String HTML_PAGE = """
<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <title>Chat distribué causal</title>
  <style>
    *{box-sizing:border-box;margin:0;padding:0}
    body{
      font-family:system-ui,-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif;
      background:#0b1220;color:#e5e7eb;height:100vh;display:flex;align-items:center;justify-content:center
    }
    .app{
      width:min(1200px,95vw);height:90vh;background:#050b16;
      border:1px solid #1f2937;border-radius:18px;overflow:hidden;
      box-shadow:0 25px 60px rgba(0,0,0,.6);
      display:flex
    }
    .sidebar{
      width:86px;background:#020617;border-right:1px solid #1f2937;
      display:flex;flex-direction:column;align-items:center;gap:14px;padding:16px 10px
    }
    .logo{
      width:46px;height:46px;border-radius:14px;
      background:linear-gradient(135deg,#22c55e,#06b6d4);
      display:flex;align-items:center;justify-content:center;
      font-weight:900;color:#02120c
    }
    .side-btn{
      width:62px;height:62px;border-radius:18px;border:1px solid #1f2937;
      background:#0b1220;color:#e5e7eb;cursor:pointer;
      font-size:11px;font-weight:600;line-height:1.1;
      display:flex;align-items:center;justify-content:center;text-align:center;
      transition:.15s ease
    }
    .side-btn:hover{background:#111a2c;transform:translateY(-1px)}
    .main{flex:1;display:flex;flex-direction:column;background:
      radial-gradient(circle at 15% 0%,rgba(34,197,94,.18),transparent 45%),
      radial-gradient(circle at 85% 0%,rgba(6,182,212,.14),transparent 45%),
      #050b16;
    }
    .header{
      padding:14px 18px;border-bottom:1px solid #1f2937;
      display:flex;align-items:center;justify-content:space-between;gap:10px
    }
    .header-left{display:flex;flex-direction:column;gap:4px}
    .title{font-size:15px;font-weight:800;letter-spacing:.2px}
    .subtitle{font-size:12px;color:#94a3b8;max-width:720px}
    .badge{
      font-size:11px;padding:6px 10px;border-radius:999px;
      border:1px solid #1f2937;background:rgba(15,23,42,.7);color:#a3b0c2;
      white-space:nowrap
    }
    .messages{
      flex:1;overflow:auto;padding:18px 18px 10px;
      display:flex;flex-direction:column;gap:10px
    }
    .empty{
      margin-top:6px;color:#64748b;font-size:12px;
      padding:10px 12px;border:1px dashed #1f2937;border-radius:12px;
      background:rgba(2,6,23,.35)
    }
    .row{display:flex;width:100%}
    .row.me{justify-content:flex-end}
    .row.other{justify-content:flex-start}
    .bubble{
      max-width:72%;
      padding:10px 12px;border-radius:16px;
      border:1px solid #1f2937;
      background:#0b1220;color:#e5e7eb;
      box-shadow:0 8px 16px rgba(0,0,0,.25)
    }
    .bubble.me{
      background:#22c55e;color:#06291f;border-color:rgba(34,197,94,.35);
      border-bottom-right-radius:6px
    }
    .bubble.other{border-bottom-left-radius:6px}
    .sender{font-size:11px;font-weight:800;margin-bottom:4px;color:#9fb3c8}
    .bubble.me .sender{color:#064e3b}
    .text{font-size:13px;line-height:1.35;white-space:pre-wrap;word-break:break-word}
    .inputbar{
      border-top:1px solid #1f2937;padding:12px 12px;background:rgba(2,6,23,.65);
      display:flex;gap:10px;align-items:center
    }
    #msg{
      flex:1;border-radius:999px;border:1px solid #1f2937;
      background:#020617;color:#e5e7eb;
      padding:10px 14px;font-size:13px
    }
    #msg:focus{outline:none;border-color:#22c55e}
    .send{
      border:none;border-radius:999px;padding:10px 16px;
      background:#22c55e;color:#06291f;font-weight:800;cursor:pointer;
      transition:.15s ease
    }
    .send:hover{background:#16a34a;transform:translateY(-1px)}
    .rightpanel{
      width:290px;background:#020617;border-left:1px solid #1f2937;
      padding:14px 14px;display:flex;flex-direction:column;gap:12px
    }
    .rightpanel.hidden{display:none}
    .rp-title{font-size:13px;font-weight:900}
    .card{
      border:1px solid #1f2937;border-radius:14px;padding:10px 10px;
      background:rgba(15,23,42,.35)
    }
    .label{font-size:12px;color:#94a3b8;margin-bottom:6px}
    .mono{
      font-family:ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,"Liberation Mono","Courier New",monospace;
      font-size:12px;color:#e5e7eb;background:#020617;border:1px solid #1f2937;
      padding:8px;border-radius:12px;overflow:auto
    }
  </style>
</head>
<body>
<div class="app">
  <div class="sidebar">
    <div class="logo">SD</div>
    <button class="side-btn" id="toggleClocks">Horloges</button>
    <button class="side-btn" onclick="location.reload()">Rafraîchir</button>
  </div>

  <div class="main">
    <div class="header">
      <div class="header-left">
        <div class="title" id="nodeTitle">Chat distribué causal</div>
        <div class="subtitle">
          Démo : multicast causal (horloges vectorielles + buffer). L’utilisateur voit uniquement les messages,
          et peut afficher les horloges internes via le panneau “Horloges”.
        </div>
      </div>
      <div class="badge">Prototype — Systèmes distribués</div>
    </div>

    <div id="messages" class="messages"></div>

    <div class="inputbar">
      <input id="msg" placeholder="Écrire un message..." autocomplete="off"/>
      <button class="send" onclick="send()">Envoyer</button>
    </div>
  </div>

  <div id="clocksPanel" class="rightpanel hidden">
    <div class="rp-title">État interne (nœud)</div>
    <div class="card">
      <div class="label">Horloge de Lamport</div>
      <div id="lamport" class="mono">-</div>
    </div>
    <div class="card">
      <div class="label">Horloge vectorielle</div>
      <div id="vector" class="mono">-</div>
    </div>
    <div class="card">
      <div class="label">Info</div>
      <div class="mono" id="info">-</div>
    </div>
  </div>
</div>

<script>
const messagesDiv = document.getElementById("messages");
const msgInput = document.getElementById("msg");
const clocksPanel = document.getElementById("clocksPanel");
const lamportSpan = document.getElementById("lamport");
const vectorSpan = document.getElementById("vector");
const infoSpan = document.getElementById("info");
const nodeTitle = document.getElementById("nodeTitle");

document.getElementById("toggleClocks").addEventListener("click", () => {
  clocksPanel.classList.toggle("hidden");
});

msgInput.addEventListener("keydown", (e) => {
  if (e.key === "Enter") send();
});

function send(){
  const text = msgInput.value.trim();
  if(!text) return;
  fetch("/send",{
    method:"POST",
    headers:{"Content-Type":"application/x-www-form-urlencoded"},
    body:"msg="+encodeURIComponent(text)
  }).then(()=>{ msgInput.value=""; });
}

function renderMessages(arr){
  messagesDiv.innerHTML = "";
  if(!arr || arr.length===0){
    const empty = document.createElement("div");
    empty.className = "empty";
    empty.textContent = "Aucun message pour l’instant. Envoyez un message pour tester le multicast causal.";
    messagesDiv.appendChild(empty);
    return;
  }
  for(const m of arr){
    const row = document.createElement("div");
    row.className = "row " + (m.dir==="out" ? "me" : "other");

    const bubble = document.createElement("div");
    bubble.className = "bubble " + (m.dir==="out" ? "me" : "other");

    const s = document.createElement("div");
    s.className = "sender";
    s.textContent = m.sender;

    const t = document.createElement("div");
    t.className = "text";
    t.textContent = m.text;

    bubble.appendChild(s);
    bubble.appendChild(t);
    row.appendChild(bubble);
    messagesDiv.appendChild(row);
  }
  messagesDiv.scrollTop = messagesDiv.scrollHeight;
}

function refreshMessages(){
  fetch("/messages").then(r=>r.json()).then(renderMessages).catch(()=>{});
}

function refreshState(){
  fetch("/state").then(r=>r.json()).then(obj=>{
    lamportSpan.textContent = obj.lamport;
    vectorSpan.textContent = obj.vector;
    infoSpan.textContent = obj.info;
    nodeTitle.textContent = "Chat distribué causal — Nœud " + obj.localId;
  }).catch(()=>{});
}

setInterval(refreshMessages, 400);
setInterval(refreshState, 700);
</script>
</body>
</html>
""";

    // ====== Petit ProcessorThread web (copie compatible) ======
    static class WebProcessorThread implements Runnable {

        private final BlockingQueue<Message> queue;
        private final int localId;
        private final LamportClock lamportClock;
        private final VectorClock vectorClock;
        private final List<Message> buffer = new ArrayList<>();

        WebProcessorThread(BlockingQueue<Message> queue, int localId, LamportClock lamportClock, VectorClock vectorClock) {
            this.queue = queue;
            this.localId = localId;
            this.lamportClock = lamportClock;
            this.vectorClock = vectorClock;
        }

        @Override
        public void run() {
            System.out.println("[Node " + localId + "] WebProcessorThread (causal) démarré.");
            try {
                while (true) {
                    Message msg = queue.take();
                    synchronized (buffer) { buffer.add(msg); }
                    tryDeliverFromBuffer();
                }
            } catch (InterruptedException e) {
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
            if (msgVC == null) return true;

            int[] localVC = vectorClock.getCurrent();
            int sender = msg.getSenderId();

            if (sender < 0 || sender >= localVC.length) return true;

            // règle 1
            if (msgVC[sender] != localVC[sender] + 1) return false;

            // règle 2
            for (int i = 0; i < localVC.length; i++) {
                if (i == sender) continue;
                if (msgVC[i] > localVC[i]) return false;
            }
            return true;
        }

        private void deliver(Message msg) {
            lamportClock.receiveEvent(msg.getLamportTime());
            vectorClock.onReceive(msg.getVectorClock());

            String senderName = (msg.getSenderId() == localId) ? "Moi" : ("Nœud " + msg.getSenderId());
            addUiMessage("in", senderName, msg.getPayload());

            System.out.println("[Node " + localId + "] [DELIVERED] " + msg +
                    " | Lamport=" + lamportClock.getTime() +
                    " | VC=" + Arrays.toString(vectorClock.getCurrent()));
        }
    }

    // ====== Utilitaires UI ======
    private static void addUiMessage(String dir, String sender, String text) {
        // éviter les messages vides
        if (text == null) text = "";
        uiMessages.add(new UiMsg(dir, sender, text));
        // (optionnel) limiter la taille mémoire
        if (uiMessages.size() > 400) {
            uiMessages.remove(0);
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static void send(HttpExchange ex, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    // ====== MAIN ======
    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            System.err.println("Usage: java sd.WebNodeMain <localId> <localPort> <nbNodes> <webPort>");
            System.exit(1);
        }

        int localId   = Integer.parseInt(args[0]);
        int localPort = Integer.parseInt(args[1]);
        int nbNodes   = Integer.parseInt(args[2]);
        int webPort   = Integer.parseInt(args[3]);

        // basePort rule: basePort = localPort - localId
        int basePort = localPort - localId;

        // construire le groupe complet
        Node[] group = new Node[nbNodes];
        for (int i = 0; i < nbNodes; i++) {
            group[i] = new Node(i, "localhost", basePort + i);
        }
        Node localNode = group[localId];

        System.out.println("[Node " + localId + "] WEB démarrage sur port TCP=" + localNode.getPort()
                + " nbNodes=" + nbNodes + " basePort=" + basePort
                + " webPort=" + webPort);

        BlockingQueue<Message> queue = new LinkedBlockingQueue<>();
        LamportClock lamportClock = new LamportClock();
        VectorClock vectorClock = new VectorClock(nbNodes, localId);
        NetworkClient client = new NetworkClient();

        // ReceiverThread existant
        new Thread(new ReceiverThread(localNode, queue), "Receiver-" + localId).start();

        // Notre Processor causal web (pour alimenter l'UI)
        new Thread(new WebProcessorThread(queue, localId, lamportClock, vectorClock), "WebProcessor-" + localId).start();

        // HTTP server
        HttpServer server = HttpServer.create(new InetSocketAddress(webPort), 0);

        // Page
        server.createContext("/", ex -> {
            try {
                send(ex, 200, "text/html; charset=utf-8", HTML_PAGE);
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                ex.close();
            }
        });

        // Envoi (broadcast)
        server.createContext("/send", ex -> {
            try {
                if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                    send(ex, 405, "text/plain; charset=utf-8", "Method Not Allowed");
                    return;
                }
                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                String payload = body.startsWith("msg=") ? body.substring(4) : body;
                payload = URLDecoder.decode(payload, StandardCharsets.UTF_8).trim();
                if (payload.isEmpty()) {
                    send(ex, 200, "text/plain; charset=utf-8", "OK");
                    return;
                }

                // Un seul event logique, même msg envoyé à tous
                lamportClock.sendEvent();
                int lamportTime = lamportClock.getTime();
                int[] vcSnapshot = vectorClock.beforeSend();

                Message msg = new Message(localId, payload, lamportTime, vcSnapshot);

                // UI: afficher côté local en "out"
                addUiMessage("out", "Moi", payload);

                // Multicast vers tous sauf soi
                for (Node dest : group) {
                    if (dest.getId() == localId) continue;
                    try {
                        client.sendMessage(dest, msg);
                    } catch (IOException ioe) {
                        System.err.println("[Node " + localId + "] erreur envoi vers " + dest + ": " + ioe.getMessage());
                    }
                }

                send(ex, 200, "text/plain; charset=utf-8", "OK");
            } catch (Exception e) {
                e.printStackTrace();
                try { send(ex, 500, "text/plain; charset=utf-8", "ERROR"); } catch (IOException ignore) {}
            } finally {
                ex.close();
            }
        });

        // Messages (JSON)
        server.createContext("/messages", ex -> {
            try {
                StringBuilder sb = new StringBuilder();
                sb.append("[");
                synchronized (uiMessages) {
                    for (int i = 0; i < uiMessages.size(); i++) {
                        UiMsg m = uiMessages.get(i);
                        sb.append("{\"dir\":\"").append(escapeJson(m.dir))
                                .append("\",\"sender\":\"").append(escapeJson(m.sender))
                                .append("\",\"text\":\"").append(escapeJson(m.text))
                                .append("\"}");
                        if (i < uiMessages.size() - 1) sb.append(",");
                    }
                }
                sb.append("]");
                send(ex, 200, "application/json; charset=utf-8", sb.toString());
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                ex.close();
            }
        });

        // State (clocks)
        server.createContext("/state", ex -> {
            try {
                String json = "{"
                        + "\"localId\":" + localId + ","
                        + "\"lamport\":" + lamportClock.getTime() + ","
                        + "\"vector\":\"" + escapeJson(vectorClock.toString()) + "\","
                        + "\"info\":\"" + escapeJson("TCP=" + localNode.getPort() + " | basePort=" + basePort + " | nbNodes=" + nbNodes) + "\""
                        + "}";
                send(ex, 200, "application/json; charset=utf-8", json);
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                ex.close();
            }
        });

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        System.out.println("🌐 Serveur web Node " + localId + " -> http://localhost:" + webPort);
    }
}