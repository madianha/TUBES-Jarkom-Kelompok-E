import java.io.*;
import java.net.*;
import java.util.*;

public class ClientHandler extends Thread {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;
    private Room currentRoom;
    private Server server;

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                handleCommand(inputLine);
            }
        } catch (IOException e) {
            System.out.println("Error handling client " + username + ": " + e.getMessage());
        } finally {
            cleanup();
        }
    }

    private void handleCommand(String input) {
        String[] tokens = input.split("\\|");
        String command = tokens[0];

        switch (command) {
            case "LOGIN":
                handleLogin(tokens);
                break;
            case "LIST_ROOMS":
                handleListRooms();
                break;
            case "CREATE_ROOM":
                handleCreateRoom(tokens);
                break;
            case "JOIN_ROOM":
                handleJoinRoom(tokens);
                break;
            case "LEAVE_ROOM":
                handleLeaveRoom();
                break;
            case "SEND_MSG":
                handleSendMessage(tokens);
                break;
            case "LIST_USERS":
                handleListUsers();
                break;
            case "KICK":
                handleKick(tokens);
                break;
            case "CLOSE_ROOM":
                handleCloseRoom();
                break;
            case "exit":
                try { socket.close(); } catch (IOException ignored) {}
                break;
            default:
                sendMessage("ERROR|Unknown command");
        }
    }

    private void handleLogin(String[] tokens) {
        if (tokens.length < 2) {
            sendMessage("ERROR|Username required");
            return;
        }
        String requestedName = tokens[1];
        if (server.registerUser(requestedName, this)) {
            this.username = requestedName;
            sendMessage("LOGIN_SUCCESS");
        } else {
            sendMessage("ERROR|Username already taken");
        }
    }

    private void handleListRooms() {
        Map<String, Room> rooms = server.getRooms();
        StringBuilder sb = new StringBuilder("ROOM_LIST|");
        for (Room room : rooms.values()) {
            sb.append(room.getName()).append(":").append(room.getUserCount()).append(",");
        }
        if (sb.length() > 10) sb.setLength(sb.length() - 1); // remove last comma
        sendMessage(sb.toString());
    }

    private void handleCreateRoom(String[] tokens) {
        if (tokens.length < 2) {
            sendMessage("ERROR|Room name required");
            return;
        }
        String roomName = tokens[1];
        if (server.createRoom(roomName, this)) {
            this.currentRoom = server.getRooms().get(roomName);
            sendMessage("CREATE_SUCCESS|" + roomName);
        } else {
            sendMessage("ERROR|Room name already exists");
        }
    }

    private void handleJoinRoom(String[] tokens) {
        if (tokens.length < 2) {
            sendMessage("ERROR|Room name required");
            return;
        }
        String roomName = tokens[1];
        Room room = server.getRooms().get(roomName);
        if (room != null) {
            if (currentRoom != null) {
                currentRoom.removeMember(this);
            }
            room.addMember(this);
            this.currentRoom = room;
            sendMessage("JOIN_SUCCESS|" + roomName);
        } else {
            sendMessage("ERROR|Room does not exist");
        }
    }

    private void handleLeaveRoom() {
        if (currentRoom != null) {
            currentRoom.removeMember(this);
            currentRoom = null;
            sendMessage("LEAVE_SUCCESS");
        } else {
            sendMessage("ERROR|Not in a room");
        }
    }

    private void handleSendMessage(String[] tokens) {
        if (tokens.length < 2) return;
        if (currentRoom != null) {
            currentRoom.broadcast("MSG|" + username + "|" + tokens[1]);
        } else {
            sendMessage("ERROR|Not in a room");
        }
    }

    private void handleListUsers() {
        if (currentRoom != null) {
            StringBuilder sb = new StringBuilder("USER_LIST|");
            for (ClientHandler member : currentRoom.getMembers()) {
                sb.append(member.getUsername()).append(",");
            }
            if (sb.length() > 10) sb.setLength(sb.length() - 1);
            sendMessage(sb.toString());
        } else {
            sendMessage("ERROR|Not in a room");
        }
    }

    private void handleKick(String[] tokens) {
        if (currentRoom == null) {
            sendMessage("ERROR|Not in a room");
            return;
        }
        if (currentRoom.getOwner() != this) {
            sendMessage("ERROR|Permission denied");
            return;
        }
        if (tokens.length < 2) {
            sendMessage("ERROR|Username required");
            return;
        }
        String targetName = tokens[1];
        if (currentRoom.kick(targetName)) {
            sendMessage("KICK_SUCCESS|" + targetName);
            currentRoom.broadcast("NOTIFY_KICK|" + targetName);
        } else {
            sendMessage("ERROR|User not found / Cannot kick owner");
        }
    }

    private void handleCloseRoom() {
        if (currentRoom == null) {
            sendMessage("ERROR|Not in a room");
            return;
        }
        if (currentRoom.getOwner() != this) {
            sendMessage("ERROR|Permission denied");
            return;
        }
        String roomName = currentRoom.getName();
        currentRoom.close();
        server.removeRoom(roomName);
        // Members already handled by currentRoom.close()
    }

    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    public String getUsername() {
        return username;
    }

    public void setCurrentRoom(Room room) {
        this.currentRoom = room;
    }

    private void cleanup() {
        if (username != null) {
            server.unregisterUser(username);
        }
        if (currentRoom != null) {
            currentRoom.removeMember(this);
        }
        try {
            socket.close();
        } catch (IOException e) {
            System.out.println("Error closing socket for " + username);
        }
    }
}
