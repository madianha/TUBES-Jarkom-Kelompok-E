import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Client {

    public static void main(String[] args) {

        String serverAddress = "127.0.0.1";
        int port = 6767;

        try (
                Socket clientSocket =
                        new Socket(serverAddress, port);

                BufferedReader inFromServer =
                        new BufferedReader(
                                new InputStreamReader(
                                        clientSocket.getInputStream()));

                PrintWriter outToServer =
                        new PrintWriter(
                                clientSocket.getOutputStream(),
                                true);

                Scanner scanner = new Scanner(System.in);
        ) {

            System.out.println("Connected to server.");

            // thread untuk menerima pesan dari server
            ServerListener listener =
                    new ServerListener(inFromServer);

            listener.start();

            // kirim pesan ke server
            while (true) {

                String message = scanner.nextLine();

                if (message.equalsIgnoreCase("exit")) {

                    outToServer.println("exit");
                    break;
                }

                outToServer.println(message);
            }

            System.out.println("Disconnected from server.");

        } catch (IOException e) {

            System.out.println(
                    "Could not connect to server: "
                            + e.getMessage());
        }
    }
}

class ServerListener extends Thread {

    private BufferedReader inFromServer;

    public ServerListener(BufferedReader in) {
        this.inFromServer = in;
    }

    @Override
    public void run() {

        try {

            String serverMessage;

            while ((serverMessage =
                    inFromServer.readLine()) != null) {

                System.out.println(serverMessage);
            }

        } catch (IOException e) {

            System.out.println(
                    "Lost connection to server.");
        }
    }
}