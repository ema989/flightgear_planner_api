package com.example.flightgear_planner_api.network.telemetry;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.util.Objects;
import java.util.function.Consumer;

public class FgUdpReceiver implements Runnable {

    private int port;
    private Consumer<String> callback;
    private DatagramSocket socket;
    private volatile boolean running = true;

    public FgUdpReceiver(int port, Consumer<String> callback) {
        Objects.requireNonNull(callback, "callback can't be null");

        if (port <= 0 || port >= 65535)
            throw new IllegalArgumentException("Invalid port number.");

        this.port = port;
        this.callback = callback;
    }

    @Override
    @SuppressWarnings("CallToPrintStackTrace")
    public void run() {
        try (DatagramSocket socket = new DatagramSocket(port)) {
            this.socket = socket;
            byte[] buffer = new byte[8192];
            DatagramPacket packet;
            String xml;

            while (running) {
                packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                xml = new String(packet.getData(), 0, packet.getLength());
                if (running)
                    callback.accept(xml);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void stop() {
        running = false;
        socket.close();
    }

}
