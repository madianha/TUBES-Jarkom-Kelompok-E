# Multi-Room Chat Protocol v1.0

This document defines the communication protocol between the Client and Server.  
All messages are sent as single-line strings terminated by a newline character (`\n`).

**Format:** `COMMAND|ARG1|ARG2|...`

---

## 1. Authentication & Identity
- **Client Request:** `LOGIN|username`
- **Server Response:** 
    - `LOGIN_SUCCESS`
    - `ERROR|Username already taken`

---

## 2. Room Management
### List Rooms
- **Client Request:** `LIST_ROOMS`
- **Server Response:** `ROOM_LIST|roomName1:userCount1,roomName2:userCount2,...`

### Create Room
- **Client Request:** `CREATE_ROOM|roomName`
- **Server Response:** 
    - `CREATE_SUCCESS|roomName`
    - `ERROR|Room name already exists`

### Join Room
- **Client Request:** `JOIN_ROOM|roomName`
- **Server Response:** 
    - `JOIN_SUCCESS|roomName`
    - `ERROR|Room is full / Room does not exist`

### Leave Room
- **Client Request:** `LEAVE_ROOM`
- **Server Response:** `LEAVE_SUCCESS`

---

## 3. Messaging
### Send Message
- **Client Request:** `SEND_MSG|message_content`
- **Server Broadcast (to Room):** `MSG|sender|message_content`

### System Notifications (Broadcast to Room)
- **Join:** `NOTIFY_JOIN|username`
- **Leave:** `NOTIFY_LEAVE|username`

---

## 4. Room Administration (Owner Only)
### List Users in Room
- **Client Request:** `LIST_USERS`
- **Server Response:** `USER_LIST|user1,user2,user3...`

### Kick User
- **Client Request:** `KICK|username`
- **Server Response:** 
    - `KICK_SUCCESS|username` (to owner)
    - `NOTIFY_KICK|username` (to room)
    - `KICKED` (to the target user)
    - `ERROR|Permission denied / User not found`

### Close Room
- **Client Request:** `CLOSE_ROOM`
- **Server Response:**
    - `ROOM_CLOSED` (to all members, forces them back to lobby)

---

## 5. Error Handling
- **Server Response:** `ERROR|Description of the error`
