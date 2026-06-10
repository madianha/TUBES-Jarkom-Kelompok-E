import java.util.ArrayList;
import java.util.List;

public class Room {
    private String name;
    private ClientHandler owner;
    private List<ClientHandler> members;

    public Room(String name, ClientHandler owner) {
        this.name = name;
        this.owner = owner;
        this.members = new ArrayList<>();
        this.members.add(owner);
    }

    public String getName() {
        return name;
    }

    public ClientHandler getOwner() {
        return owner;
    }

    public synchronized void addMember(ClientHandler client) {
        members.add(client);
        broadcast("NOTIFY_JOIN|" + client.getUsername());
    }

    public synchronized void removeMember(ClientHandler client) {
        members.remove(client);
        broadcast("NOTIFY_LEAVE|" + client.getUsername());
    }

    public synchronized void broadcast(String message) {
        for (ClientHandler member : members) {
            member.sendMessage(message);
        }
    }

    public synchronized void broadcastExcept(String message, ClientHandler skipClient) {
        for (ClientHandler member : members) {
            if (member != skipClient) {
                member.sendMessage(message);
            }
        }
    }

    public List<ClientHandler> getMembers() {
        return new ArrayList<>(members);
    }

    public int getUserCount() {
        return members.size();
    }

    public synchronized void close() {
        broadcast("ROOM_CLOSED");
        for (ClientHandler member : members) {
            member.setCurrentRoom(null);
        }
        members.clear();
    }

    public synchronized boolean kick(String username) {
        ClientHandler target = null;
        for (ClientHandler member : members) {
            if (member.getUsername().equals(username)) {
                target = member;
                break;
            }
        }

        if (target != null && target != owner) {
            target.sendMessage("KICKED");
            removeMember(target);
            target.setCurrentRoom(null);
            return true;
        }
        return false;
    }
}
