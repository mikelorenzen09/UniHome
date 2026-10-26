package dk.via.pro3.mavenproject.Server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class GroupMulticastServer {
    final static String INET_ADDR = "228.1.2.3";
    final static int PORT = 6789;
    public static void main(String[] args) {
        String [] techs = {"Java","C#-Blazor","WebSocket","SignalR","Spring Boot", "gRPC"};
        try {
            InetAddress address = InetAddress.getByName(INET_ADDR);
            try (DatagramSocket serverSocket = new DatagramSocket()) {
                for (String t : techs) {
                    int grp = getRandomGroup();
                    String msg = "Group" + grp + " is using [" + t + "] in their project";
                    byte[] msgBytes = msg.getBytes(StandardCharsets.UTF_8);
                    DatagramPacket msgPkt =
                            new DatagramPacket(msgBytes, msgBytes.length, address, PORT);
                    serverSocket.send(msgPkt);
                    System.out.println("==>> Server has sent a packet with message: " + msg);
                    TimeUnit.SECONDS.sleep(5);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static int getRandomGroup() {
        return ThreadLocalRandom.current().nextInt(1, 11);
    }
}
