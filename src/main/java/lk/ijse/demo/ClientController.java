package lk.ijse.demo;

import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;

public class ClientController {
    public TextArea txtArea;
    public TextField txtMessage;
    public TextField txtUserName;
    private Socket socket;
    private DataOutputStream dataOutputStream;
    private DataInputStream dataInputStream;
    private String username;

    public void initialize() {
//        implement a proper username dialog
        promptForUsername();
    }

    private void promptForUsername() {
        username = "User" + System.currentTimeMillis() % 1000;
    }

    private void receiveMessages() {
        while (socket != null && !socket.isClosed()) {
            try {
                String header = dataInputStream.readUTF();
                String[] parts = header.split(":", 2);
                String type = parts[0];
                String content = parts[1];

                Platform.runLater(() -> {
                    switch (type) {
                        case "TEXT":
                            txtArea.appendText(content + "\n");
                            break;
                        case "JOIN":
                            txtArea.appendText(content + " joined the chat\n");
                            break;
                        case "LEAVE":
                            txtArea.appendText(content + " left the chat\n");
                            break;
                    }
                });
            } catch (IOException e) {
                System.err.println("Error receiving message: " + e.getMessage());
                closeConnection();
                break;
            }
        }
    }

    private void closeConnection() {
        try {
            if (socket != null && !socket.isClosed() && dataOutputStream != null) {
                dataOutputStream.writeUTF("LEAVE:" + username);
            }
            if (dataInputStream != null) dataInputStream.close();
            if (dataOutputStream != null) dataOutputStream.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }

    public void btnConnectOnAction(ActionEvent actionEvent) {
        new Thread(() -> {
            try {
                socket = new Socket("localhost", 5000);
                System.out.println("Connected to server");

                dataOutputStream = new DataOutputStream(socket.getOutputStream());
                dataInputStream = new DataInputStream(socket.getInputStream());

                // Send username to server
                dataOutputStream.writeUTF("JOIN:" + username);

                receiveMessages();

            } catch (IOException e) {
                System.err.println("Failed to connect: " + e.getMessage());
                Platform.runLater(() -> txtArea.appendText("Connection failed!\n"));
            }
        }).start();
    }

    public void btnDisconnectOnAction(ActionEvent actionEvent) {
        try {
            if (socket != null && !socket.isClosed() && dataOutputStream != null) {
                dataOutputStream.writeUTF("LEAVE:" + username);
            }
            if (dataInputStream != null) dataInputStream.close();
            if (dataOutputStream != null) dataOutputStream.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }

    public void btnSendOnAction(ActionEvent actionEvent) {
        try {
            String text = txtMessage.getText().trim();
            if (!text.isEmpty()) {
                dataOutputStream.writeUTF(text);
                dataOutputStream.flush();
                txtArea.appendText("Client"+ username + " : " + text + "\n");
                txtMessage.clear();
            }
        } catch (Exception e) {
            txtArea.appendText("Failed to send message.\n");
        }
    }
}
