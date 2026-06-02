import java.io.*;
import java.net.*;

public class Server {

    public static void main(String[] args) {

        int port = 6767;

        try (ServerSocket welcomeSocket = new ServerSocket(port)) {

            System.out.println("Server started on port " + port);

            while (true) {

                System.out.println("Waiting for client...");

                Socket connectionSocket = welcomeSocket.accept();

                System.out.println("Client connected: "
                        + connectionSocket.getInetAddress());

                ClientHandler clientThread =
                        new ClientHandler(connectionSocket);

                clientThread.start();
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}

class ClientHandler extends Thread {

    private Socket connectionSocket;

    public ClientHandler(Socket socket) {
        this.connectionSocket = socket;
    }

    @Override
    public void run() {

        try (
                BufferedReader inFromClient =
                        new BufferedReader(
                                new InputStreamReader(
                                        connectionSocket.getInputStream()));

                PrintWriter outToClient =
                        new PrintWriter(
                                connectionSocket.getOutputStream(),
                                true);
        ) {

            outToClient.println("Connected to server!");

            String clientMessage;

            while ((clientMessage = inFromClient.readLine()) != null) {

                System.out.println("Client says: " + clientMessage);

                if (clientMessage.equalsIgnoreCase("exit")) {

                    outToClient.println("Disconnected from server.");
                    break;
                }

                // response ke client
                outToClient.println("Server received: " + clientMessage);
            }

            System.out.println("Client disconnected.");

        } catch (IOException e) {

            System.out.println("Connection error: " + e.getMessage());

        } finally {

            try {
                connectionSocket.close();
            } catch (IOException e) {
                System.out.println("Could not close socket.");
            }
        }
    }
}