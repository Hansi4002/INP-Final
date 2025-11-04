package lk.ijse.demo;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Server {
    private ServerSocket serverSocket;
    private final List<ClientHandler> clients = new ArrayList<>();
    private static final int PORT = 5000;
    private boolean isRunning = true;

    public static void main(String[] args) {
        new Server().startServer();
    }
//server is running on terminal
    public void startServer() {
        try {
            serverSocket = new ServerSocket(PORT);
            System.out.println("Server started on port " + PORT);
            System.out.println("Waiting for clients...");

//             Start console input thread for server messages
            startServerInputThread();

            // Accept client connections
            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress().getHostAddress());

                ClientHandler clientHandler = new ClientHandler(clientSocket);
                clients.add(clientHandler);
                new Thread(clientHandler).start();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
            stopServer();
        }
    }

    private void startServerInputThread() {
        new Thread(() -> {
            Scanner scanner = new Scanner(System.in);
            while (isRunning) {
                String message = scanner.nextLine();
                if (message.equalsIgnoreCase("/exit")) {
                    isRunning = false;
                    stopServer();
                    break;
                } else if (message.startsWith("/list")) {
                    listConnectedClients();
                }else {
                    // Broadcast message from server
                    broadcastMessage("TEXT:Server: " + message, null);
                }
            }
            scanner.close();
        }).start();
    }

    private void listConnectedClients() {
        System.out.println("\n=== Connected Clients ===");
        if (clients.isEmpty()) {
            System.out.println("No clients connected");
        } else {
            for (ClientHandler client : clients) {
                System.out.println("- " + client.username +
                        " (" + client.clientSocket.getInetAddress().getHostAddress() + ")");
            }
        }
        System.out.println("=====================\n");
    }

    private void broadcastMessage(String message, ClientHandler sender) {
        System.out.println(message);

        List<ClientHandler> clientsCopy = new ArrayList<>(clients);
        for (ClientHandler client : clientsCopy) {
            if (!client.sendMessage(message)) {
                clients.remove(client);
            }
        }
    }

    public void stopServer() {
        try {
            isRunning = false;
            broadcastMessage("TEXT:Server: Server is shutting down...", null);

            for (ClientHandler client : clients) {
                client.closeConnection();
            }
            clients.clear();

            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            System.out.println("Server stopped");
        } catch (IOException e) {
            System.err.println("Error stopping server: " + e.getMessage());
        }
    }

    private class ClientHandler implements Runnable {
        private final Socket clientSocket;
        private DataInputStream dataInputStream;
        private DataOutputStream dataOutputStream;
        private String username = "";

        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
            try {
                this.dataInputStream = new DataInputStream(socket.getInputStream());
                this.dataOutputStream = new DataOutputStream(socket.getOutputStream());
            } catch (IOException e) {
                System.err.println("Error creating streams: " + e.getMessage());
                closeConnection();
            }
        }

        @Override
        public void run() {
            while (clientSocket != null && !clientSocket.isClosed() && isRunning) {
                try {
                    String message = dataInputStream.readUTF();
                    String[] parts = message.split(":", 3);
                    String type = parts[0];
                    String content = parts[1];

                    switch (type) {
                        case "JOIN":
                            username = content;
                            broadcastMessage("JOIN:" + username, this);
                            break;
                        case "TEXT":
                            broadcastMessage(type + ":" + content, this);
                            break;
                        case "LEAVE":
                            broadcastMessage("LEAVE:" + content, this);
                            closeConnection();
                            return;
                    }

                } catch (IOException e) {
                    if (isRunning) {
                        System.err.println("Client disconnected: " +
                                clientSocket.getInetAddress().getHostAddress());
                        if (!username.isEmpty()) {
                            broadcastMessage("LEAVE:" + username, this);
                        }
                        clients.remove(this);
                        closeConnection();
                    }
                    break;
                }
            }
        }

        public boolean sendMessage(String message) {
            try {
                if (clientSocket != null && !clientSocket.isClosed()) {
                    dataOutputStream.writeUTF(message);
                    dataOutputStream.flush();
                    return true;
                }
            } catch (IOException e) {
                System.err.println("Error sending to client: " + e.getMessage());
                closeConnection();
            }
            return false;
        }

        public void closeConnection() {
            try {
                if (dataInputStream != null) dataInputStream.close();
                if (dataOutputStream != null) dataOutputStream.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing client connection: " + e.getMessage());
            }
        }
    }
}
