package App;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;


// Diambil dari netbeans
public class ChatClientGUI extends JFrame {
    private CardLayout cardLayout;
    private JPanel mainPanel;

    private JTextField ipField;
    private JTextField usernameField;
    private JButton loginButton;

    private DefaultListModel<String> roomListModel;
    private JList<String> roomList;
    private JTextField newRoomField;
    private JButton createRoomButton;
    private JButton joinRoomButton;
    private JButton refreshRoomsButton;

    private JTextPane chatPane;
    private JTextField messageField;
    private JButton sendButton;
    private JButton leaveRoomButton;
    private JLabel roomTitleLabel;
    private DefaultListModel<String> userListModel;
    private JList<String> userList;
    private JButton kickButton;
    private JButton closeRoomButton;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;
    private String currentRoom;
    private boolean isOwner;

    public ChatClientGUI() {
        setTitle("Multi-Room Chat");
        setSize(700, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        setupLoginPanel();
        setupLobbyPanel();
        setupChatPanel();

        add(mainPanel);
        cardLayout.show(mainPanel, "LOGIN");

        setVisible(true);
    }

    private void setupLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(240, 240, 245));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JLabel title = new JLabel("Welcome to Chat");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1; gbc.gridy = 1;
        panel.add(new JLabel("Server IP:"), gbc);
        gbc.gridx = 1;
        ipField = new JTextField("127.0.0.1", 15);
        panel.add(ipField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        usernameField = new JTextField(15);
        panel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        loginButton = new JButton("Login");
        loginButton.setPreferredSize(new Dimension(100, 30));
        loginButton.addActionListener(e -> handleLogin());
        panel.add(loginButton, gbc);

        mainPanel.add(panel, "LOGIN");
    }

    private void setupLobbyPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        roomListModel = new DefaultListModel<>();
        roomList = new JList<>(roomListModel);
        roomList.setFont(new Font("Arial", Font.PLAIN, 14));
        JScrollPane scrollPane = new JScrollPane(roomList);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Available Rooms"));
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel sidePanel = new JPanel();
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));
        sidePanel.setPreferredSize(new Dimension(200, 0));

        newRoomField = new JTextField();
        newRoomField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        
        sidePanel.add(new JLabel("Create New Room:"));
        sidePanel.add(Box.createRigidArea(new Dimension(0, 5)));
        sidePanel.add(newRoomField);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 5)));
        
        createRoomButton = new JButton("Create Room");
        createRoomButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        createRoomButton.addActionListener(e -> handleCreateRoom());
        sidePanel.add(createRoomButton);
        
        sidePanel.add(Box.createRigidArea(new Dimension(0, 20)));
        
        joinRoomButton = new JButton("Join Selected Room");
        joinRoomButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        joinRoomButton.addActionListener(e -> handleJoinRoom());
        sidePanel.add(joinRoomButton);
        
        sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        
        refreshRoomsButton = new JButton("Refresh List");
        refreshRoomsButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        refreshRoomsButton.addActionListener(e -> out.println("LIST_ROOMS"));
        sidePanel.add(refreshRoomsButton);

        panel.add(sidePanel, BorderLayout.EAST);

        mainPanel.add(panel, "LOBBY");
    }

    private void setupChatPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        roomTitleLabel = new JLabel("Room: None");
        roomTitleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        panel.add(roomTitleLabel, BorderLayout.NORTH);

        chatPane = new JTextPane();
        chatPane.setEditable(false);
        panel.add(new JScrollPane(chatPane), BorderLayout.CENTER);

        // User list sebelah knan
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        JPanel userPanel = new JPanel(new BorderLayout(5, 5));
        userPanel.setBorder(BorderFactory.createTitledBorder("Users"));
        userPanel.add(new JScrollPane(userList), BorderLayout.CENTER);
        
        JPanel adminPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        kickButton = new JButton("Kick User");
        kickButton.setEnabled(false);
        kickButton.addActionListener(e -> handleKick());
        adminPanel.add(kickButton);

        closeRoomButton = new JButton("Close Room");
        closeRoomButton.setEnabled(false);
        closeRoomButton.addActionListener(e -> handleCloseRoom());
        adminPanel.add(closeRoomButton);
        
        userPanel.add(adminPanel, BorderLayout.SOUTH);
        userPanel.setPreferredSize(new Dimension(150, 0));
        panel.add(userPanel, BorderLayout.EAST);

        // input msg
        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));
        messageField = new JTextField();
        messageField.addActionListener(e -> handleSendMessage());
        inputPanel.add(messageField, BorderLayout.CENTER);
        
        sendButton = new JButton("Send");
        sendButton.addActionListener(e -> handleSendMessage());
        inputPanel.add(sendButton, BorderLayout.EAST);
        
        leaveRoomButton = new JButton("Leave Room");
        leaveRoomButton.addActionListener(e -> out.println("LEAVE_ROOM"));
        inputPanel.add(leaveRoomButton, BorderLayout.WEST);

        panel.add(inputPanel, BorderLayout.SOUTH);

        mainPanel.add(panel, "CHAT");
    }

    private void appendMessage(String sender, String message, Color color, boolean isSystem) {
        StyledDocument doc = chatPane.getStyledDocument();
        SimpleAttributeSet keyWord = new SimpleAttributeSet();
        StyleConstants.setForeground(keyWord, color);
        StyleConstants.setBold(keyWord, isSystem);

        try {
            if (isSystem) {
                doc.insertString(doc.getLength(), "[System] " + message + "\n", keyWord);
            } else {
                StyleConstants.setBold(keyWord, true);
                doc.insertString(doc.getLength(), sender + ": ", keyWord);
                StyleConstants.setBold(keyWord, false);
                doc.insertString(doc.getLength(), message + "\n", keyWord);
            }
            chatPane.setCaretPosition(doc.getLength());
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    private void handleLogin() {
        String user = usernameField.getText().trim();
        String ip = ipField.getText().trim();
        if (user.isEmpty() || ip.isEmpty()) return;

        try {
            socket = new Socket(ip, 6767);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            out.println("LOGIN|" + user);
            
            new Thread(this::listenToServer).start();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not connect to server");
        }
    }

    private void handleCreateRoom() {
        String room = newRoomField.getText().trim();
        if (!room.isEmpty()) {
            out.println("CREATE_ROOM|" + room);
            isOwner = true;
        }
    }

    private void handleJoinRoom() {
        String selected = roomList.getSelectedValue();
        if (selected != null) {
            String roomName = selected.split(":")[0];
            out.println("JOIN_ROOM|" + roomName);
            isOwner = false;
        }
    }

    private void handleSendMessage() {
        String msg = messageField.getText().trim();
        if (!msg.isEmpty()) {
            out.println("SEND_MSG|" + msg);
            messageField.setText("");
        }
    }

    private void handleKick() {
        String selectedUser = userList.getSelectedValue();
        if (selectedUser != null && !selectedUser.equals(username)) {
            out.println("KICK|" + selectedUser);
        }
    }

    private void handleCloseRoom() {
        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to close the room?");
        if (confirm == JOptionPane.YES_OPTION) {
            out.println("CLOSE_ROOM");
        }
    }

    private void listenToServer() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                String[] tokens = line.split("\\|");
                String command = tokens[0];

                SwingUtilities.invokeLater(() -> {
                    switch (command) {
                        case "LOGIN_SUCCESS":
                            username = usernameField.getText().trim();
                            cardLayout.show(mainPanel, "LOBBY");
                            out.println("LIST_ROOMS");
                            break;
                        case "ROOM_LIST":
                            updateRoomList(tokens);
                            break;
                        case "CREATE_SUCCESS":
                        case "JOIN_SUCCESS":
                            currentRoom = tokens[1];
                            roomTitleLabel.setText("Room: " + currentRoom);
                            chatPane.setText("");
                            cardLayout.show(mainPanel, "CHAT");
                            out.println("LIST_USERS");
                            updateAdminButtons();
                            break;
                        case "MSG":
                            Color msgColor = tokens[1].equals(username) ? new Color(0, 100, 0) : Color.BLUE;
                            appendMessage(tokens[1], tokens[2], msgColor, false);
                            break;
                        case "NOTIFY_JOIN":
                            appendMessage("System", tokens[1] + " joined the room.", Color.GRAY, true);
                            out.println("LIST_USERS");
                            break;
                        case "NOTIFY_LEAVE":
                            appendMessage("System", tokens[1] + " left the room.", Color.GRAY, true);
                            out.println("LIST_USERS");
                            break;
                        case "NOTIFY_KICK":
                            appendMessage("System", tokens[1] + " was kicked from the room.", Color.RED, true);
                            out.println("LIST_USERS");
                            break;
                        case "USER_LIST":
                            updateUserList(tokens);
                            break;
                        case "LEAVE_SUCCESS":
                        case "ROOM_CLOSED":
                        case "KICKED":
                            if (command.equals("ROOM_CLOSED")) {
                                JOptionPane.showMessageDialog(this, "The room was closed by the owner.");
                            } else if (command.equals("KICKED")) {
                                JOptionPane.showMessageDialog(this, "You have been kicked from the room.");
                            }
                            cardLayout.show(mainPanel, "LOBBY");
                            out.println("LIST_ROOMS");
                            currentRoom = null;
                            isOwner = false;
                            break;
                        case "ERROR":
                            JOptionPane.showMessageDialog(this, tokens[1]);
                            break;
                    }
                });
            }
        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, "Connection lost");
                cardLayout.show(mainPanel, "LOGIN");
            });
        }
    }


    private void updateRoomList(String[] tokens) {
        roomListModel.clear();
        if (tokens.length > 1) {
            String[] rooms = tokens[1].split(",");
            for (String r : rooms) {
                roomListModel.addElement(r);
            }
        }
    }

    private void updateUserList(String[] tokens) {
        userListModel.clear();
        if (tokens.length > 1) {
            String[] users = tokens[1].split(",");
            for (String u : users) {
                userListModel.addElement(u);
            }
        }
    }

    private void updateAdminButtons() {
        kickButton.setEnabled(isOwner);
        closeRoomButton.setEnabled(isOwner);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ChatClientGUI::new);
    }
}
