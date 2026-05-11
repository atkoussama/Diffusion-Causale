package sd;

import java.util.Arrays;

public class Message {

    private final int senderId;
    private final String payload;
    private final int lamportTime;
    private final int[] vectorClock;

    public Message(int senderId, String payload, int lamportTime, int[] vectorClock) {
        this.senderId = senderId;
        this.payload = payload;
        this.lamportTime = lamportTime;
        this.vectorClock = (vectorClock == null ? null : vectorClock.clone());
    }

    public int getSenderId() {
        return senderId;
    }

    public String getPayload() {
        return payload;
    }

    public int getLamportTime() {
        return lamportTime;
    }

    public int[] getVectorClock() {
        return (vectorClock == null ? null : vectorClock.clone());
    }

    @Override
    public String toString() {
        return "Message{senderId=" + senderId
                + ", lamportTime=" + lamportTime
                + ", vectorClock=" + Arrays.toString(vectorClock)
                + ", payload='" + payload + "'}";
    }

    /** Format texte : senderId|lamport|v0,v1,v2|payload */
    public String serialize() {
        StringBuilder sb = new StringBuilder();
        sb.append(senderId).append("|")
          .append(lamportTime).append("|");
        if (vectorClock != null) {
            for (int i = 0; i < vectorClock.length; i++) {
                if (i > 0) sb.append(",");
                sb.append(vectorClock[i]);
            }
        }
        sb.append("|").append(payload);
        return sb.toString();
    }

    public static Message deserialize(String line) {
        // senderId|lamport|vc|payload
        String[] parts = line.split("\\|", 4);
        if (parts.length < 4) {
            throw new IllegalArgumentException("Ligne invalide: " + line);
        }
        int senderId = Integer.parseInt(parts[0]);
        int lamport = Integer.parseInt(parts[1]);

        String vcPart = parts[2];
        int[] vc = null;
        if (!vcPart.isEmpty()) {
            String[] nums = vcPart.split(",");
            vc = new int[nums.length];
            for (int i = 0; i < nums.length; i++) {
                vc[i] = Integer.parseInt(nums[i]);
            }
        }

        String payload = parts[3];
        return new Message(senderId, payload, lamport, vc);
    }
}
