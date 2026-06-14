package network;

import controller.commandController;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class TcpServer {
    private final int port;
    private final commandController controller;
    private final ExecutorService threadPool = Executors.newFixedThreadPool(10);

    public TcpServer(int port, commandController controller) {
        this.port = port;
        this.controller = controller;
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[PHASE 3] Multithreaded Server on port " + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected from: " + clientSocket.getInetAddress());
                threadPool.execute(() -> handleClient(clientSocket));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void handleClient(Socket socket) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
            String message;
            while ((message = reader.readLine()) != null) {
                String response = controller.process(message);
                writer.println(response);
                if (message.equalsIgnoreCase("exit")) break;
            }
        } catch (IOException e) {
            System.out.println("A client disconnected.");
        } finally {
            try { socket.close(); } catch (IOException e) { e.printStackTrace(); }
        }
    }
}