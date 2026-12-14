package com.panoti.app;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RoomRepository {
    public interface RoomCallback {
        void onSuccess(String roomId, String joinCode);
        void onError(Exception error);
    }

    public interface RoomListener {
        void onRoomUpdated(Map<String, Object> room, java.util.List<Map<String, Object>> members);
        void onError(Exception error);
    }

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final SecureRandom random = new SecureRandom();

    private FirebaseUser requireUser() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) throw new IllegalStateException("Sign in before using rooms.");
        return user;
    }

    private String makeCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
        }
        return code.toString();
    }

    public void createRoom(String gameType, RoomCallback callback) {
        FirebaseUser user;
        try {
            user = requireUser();
        } catch (Exception error) {
            callback.onError(error);
            return;
        }

        String displayName = user.getDisplayName();
        String email = user.getEmail();
        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = email != null && email.contains("@")
                    ? email.substring(0, email.indexOf('@')) : "Player";
        }

        final String playerName = displayName;
        final String roomId = db.collection("rooms").document().getId();
        final String code = makeCode();
        final DocumentReference roomRef = db.collection("rooms").document(roomId);
        final DocumentReference codeRef = db.collection("roomCodes").document(code);
        final DocumentReference memberRef = roomRef.collection("members").document(user.getUid());

        db.runTransaction(transaction -> {
            if (transaction.get(codeRef).exists()) {
                throw new IllegalStateException("Code collision. Please try creating the room again.");
            }

            Map<String, Object> room = new HashMap<>();
            room.put("roomId", roomId);
            room.put("hostUid", user.getUid());
            room.put("gameType", gameType);
            room.put("status", "WAITING");
            room.put("maxPlayers", "Ludo".equalsIgnoreCase(gameType) ? 5 : 12);
            room.put("createdAt", FieldValue.serverTimestamp());
            transaction.set(roomRef, room);

            Map<String, Object> codeData = new HashMap<>();
            codeData.put("roomId", roomId);
            codeData.put("createdBy", user.getUid());
            codeData.put("createdAt", FieldValue.serverTimestamp());
            transaction.set(codeRef, codeData);

            Map<String, Object> member = new HashMap<>();
            member.put("uid", user.getUid());
            member.put("displayName", playerName);
            member.put("role", "HOST");
            member.put("joinedAt", FieldValue.serverTimestamp());
            transaction.set(memberRef, member);
            return null;
        }).addOnSuccessListener(unused -> callback.onSuccess(roomId, code))
          .addOnFailureListener(callback::onError);
    }

    public void joinRoom(String rawCode, RoomCallback callback) {
        FirebaseUser user;
        try {
            user = requireUser();
        } catch (Exception error) {
            callback.onError(error);
            return;
        }

        final String code = rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-HJ-NP-Z2-9]{6}")) {
            callback.onError(new IllegalArgumentException("Enter a valid 6-character room code."));
            return;
        }

        String displayName = user.getDisplayName();
        String email = user.getEmail();
        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = email != null && email.contains("@")
                    ? email.substring(0, email.indexOf('@')) : "Player";
        }
        final String playerName = displayName;
        final String uid = user.getUid();
        final DocumentReference codeRef = db.collection("roomCodes").document(code);

        codeRef.get().addOnSuccessListener(codeSnapshot -> {
            if (!codeSnapshot.exists()) {
                callback.onError(new IllegalStateException("That room code was not found."));
                return;
            }
            String roomId = codeSnapshot.getString("roomId");
            if (roomId == null || roomId.isEmpty()) {
                callback.onError(new IllegalStateException("This room code is invalid."));
                return;
            }
            DocumentReference roomRef = db.collection("rooms").document(roomId);
            roomRef.get().addOnSuccessListener(room -> {
                if (!room.exists()) {
                    callback.onError(new IllegalStateException("This room is no longer available."));
                    return;
                }
                if (!"WAITING".equals(room.getString("status"))) {
                    callback.onError(new IllegalStateException("This room has already started or closed."));
                    return;
                }
                roomRef.collection("members").get().addOnSuccessListener(currentMembers -> {
                    boolean alreadyMember = false;
                    for (DocumentSnapshot existing : currentMembers.getDocuments()) {
                        if (uid.equals(existing.getId())) {
                            alreadyMember = true;
                            break;
                        }
                    }
                    long maxPlayers = room.getLong("maxPlayers") == null
                            ? 12L : room.getLong("maxPlayers");
                    if (currentMembers.size() >= maxPlayers && !alreadyMember) {
                        callback.onError(new IllegalStateException("This room is full."));
                        return;
                    }
                    if (alreadyMember) {
                        callback.onSuccess(roomId, code);
                        return;
                    }
                    Map<String, Object> member = new HashMap<>();
                    member.put("uid", uid);
                    member.put("displayName", playerName);
                    member.put("role", "PLAYER");
                    member.put("joinedAt", FieldValue.serverTimestamp());
                    roomRef.collection("members").document(uid).set(member)
                            .addOnSuccessListener(unused -> callback.onSuccess(roomId, code))
                            .addOnFailureListener(callback::onError);
                }).addOnFailureListener(callback::onError);
            }).addOnFailureListener(callback::onError);
        }).addOnFailureListener(callback::onError);
    }

    public void startRoom(String roomId, RoomCallback callback) {
        FirebaseUser user;
        try {
            user = requireUser();
        } catch (Exception error) {
            callback.onError(error);
            return;
        }
        final String uid = user.getUid();
        DocumentReference roomRef = db.collection("rooms").document(roomId);
        roomRef.get().addOnSuccessListener(room -> {
            if (!room.exists()) {
                callback.onError(new IllegalStateException("This room no longer exists."));
                return;
            }
            if (!uid.equals(room.getString("hostUid"))) {
                callback.onError(new IllegalStateException("Only the host can start this game."));
                return;
            }
            if (!"WAITING".equals(room.getString("status"))) {
                callback.onError(new IllegalStateException("This room is not waiting to start."));
                return;
            }
            roomRef.collection("members").get().addOnSuccessListener(members -> {
                String gameType = room.getString("gameType");
                int minimumPlayers = "Imposter".equalsIgnoreCase(gameType) ? 4
                        : ("Barf Pani".equalsIgnoreCase(gameType)
                        || "Hide & Seek".equalsIgnoreCase(gameType)) ? 3
                        : "Mafia".equalsIgnoreCase(gameType) ? 6
                        : "Ludo".equalsIgnoreCase(gameType) ? 3 : 2;
                if ("Ludo".equalsIgnoreCase(gameType) && members.size() > 5) {
                    callback.onError(new IllegalStateException("Ludo supports up to four players plus the host."));
                    return;
                }
                if (members.size() < minimumPlayers) {
                    String requirement = "Imposter".equalsIgnoreCase(gameType)
                            ? "Imposter needs a host moderator plus at least three players."
                            : "Mafia".equalsIgnoreCase(gameType)
                            ? "Mafia needs a host moderator plus at least five players."
                            : "Ludo".equalsIgnoreCase(gameType)
                            ? "Ludo needs a host moderator plus at least two players."
                            : "This game needs more players before it can start.";
                    callback.onError(new IllegalStateException(requirement));
                    return;
                }
                Map<String, Object> update = new HashMap<>();
                update.put("status", "IN_PROGRESS");
                update.put("startedAt", FieldValue.serverTimestamp());
                roomRef.update(update)
                        .addOnSuccessListener(unused -> callback.onSuccess(roomId, ""))
                        .addOnFailureListener(callback::onError);
            }).addOnFailureListener(callback::onError);
        }).addOnFailureListener(callback::onError);
    }

    public void leaveRoom(String roomId, RoomCallback callback) {
        FirebaseUser user;
        try { user = requireUser(); } catch (Exception error) { callback.onError(error); return; }
        final String uid = user.getUid();
        DocumentReference roomRef = db.collection("rooms").document(roomId);
        DocumentReference memberRef = roomRef.collection("members").document(uid);
        DocumentReference voteRef = roomRef.collection("votes").document(uid);
        DocumentReference privateRef = roomRef.collection("private").document(uid);
        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot room = transaction.get(roomRef);
            if (!room.exists()) return null;
            if (uid.equals(room.getString("hostUid"))) {
                transaction.update(roomRef, "status", "CLOSED", "closedAt", FieldValue.serverTimestamp());
            } else {
                com.google.firebase.firestore.DocumentSnapshot member = transaction.get(memberRef);
                com.google.firebase.firestore.DocumentSnapshot privateState = transaction.get(privateRef);
                Object gameStateValue = room.get("gameState");
                boolean voting = gameStateValue instanceof Map
                        && "VOTING".equals(((Map<?, ?>) gameStateValue).get("phase"));
                com.google.firebase.firestore.DocumentSnapshot vote = voting
                        ? transaction.get(voteRef) : null;
                if (member.exists()) transaction.delete(memberRef);
                if (privateState.exists()) transaction.delete(privateRef);
                if (vote != null && vote.exists()) {
                    // The host counts live vote documents; no room-wide write is needed here.
                    transaction.delete(voteRef);
                }
            }
            return null;
        }).addOnSuccessListener(unused -> callback.onSuccess(roomId, ""))
          .addOnFailureListener(callback::onError);
    }

    public com.google.firebase.firestore.ListenerRegistration listen(String roomId, RoomListener listener) {
        DocumentReference roomRef = db.collection("rooms").document(roomId);
        final Map<String, Object>[] latestRoom = new Map[]{null};
        final java.util.List<Map<String, Object>>[] latestMembers = new java.util.List[]{new java.util.ArrayList<>()};

        com.google.firebase.firestore.ListenerRegistration roomRegistration =
                roomRef.addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(error);
                        return;
                    }
                    if (snapshot == null || !snapshot.exists()) {
                        listener.onError(new IllegalStateException("This room no longer exists."));
                        return;
                    }
                    latestRoom[0] = snapshot.getData();
                    listener.onRoomUpdated(latestRoom[0], latestMembers[0]);
                });

        com.google.firebase.firestore.ListenerRegistration memberRegistration =
                roomRef.collection("members").addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        listener.onError(error);
                        return;
                    }
                    java.util.List<Map<String, Object>> members = new java.util.ArrayList<>();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot document : snapshots) {
                            Map<String, Object> member = new HashMap<>(document.getData());
                            member.put("_uid", document.getId());
                            members.add(member);
                        }
                    }
                    latestMembers[0] = members;
                    if (latestRoom[0] != null) listener.onRoomUpdated(latestRoom[0], latestMembers[0]);
                });

        return () -> {
            roomRegistration.remove();
            memberRegistration.remove();
        };
    }
}
