package Server;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class Server {
    private int port;
    private Map<String, ClientHandler> activeUsers = new ConcurrentHashMap<>();
    private Map<String, Room> rooms = new ConcurrentHashMap<>();

    public Server(int port) {
        this.port = port;
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server started on port " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress());

                ClientHandler clientThread = new ClientHandler(clientSocket, this);
                clientThread.start();
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    public synchronized boolean registerUser(String username, ClientHandler handler) {
        if (activeUsers.containsKey(username)) {
            return false;
        }
        activeUsers.put(username, handler);
        return true;
    }

    public synchronized void unregisterUser(String username) {
        activeUsers.remove(username);
    }

    public synchronized boolean createRoom(String roomName, ClientHandler owner) {
        if (rooms.containsKey(roomName)) {
            return false;
        }
        Room newRoom = new Room(roomName, owner);
        rooms.put(roomName, newRoom);
        return true;
    }

    public synchronized void removeRoom(String roomName) {
        Room room = rooms.remove(roomName);
        if (room != null) {
            room.close();
        }
    }

    public Map<String, Room> getRooms() {
        return rooms;
    }

    public static void main(String[] args) {
        int port = 6767;
        Server server = new Server(port);
        server.start();
    }
}

