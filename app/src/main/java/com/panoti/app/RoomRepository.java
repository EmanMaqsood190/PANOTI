package com.panoti.app;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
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
            room.put("maxPlayers", 12);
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
        final DocumentReference codeRef = db.collection("roomCodes").document(code);

        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot codeSnapshot = transaction.get(codeRef);
            if (!codeSnapshot.exists()) {
                throw new IllegalStateException("That room code was not found.");
            }

            String roomId = codeSnapshot.getString("roomId");
            if (roomId == null || roomId.isEmpty()) {
                throw new IllegalStateException("This room code is invalid.");
            }

            DocumentReference roomRef = db.collection("rooms").document(roomId);
            DocumentReference memberRef = roomRef.collection("members").document(user.getUid());
            com.google.firebase.firestore.DocumentSnapshot roomSnapshot = transaction.get(roomRef);
            if (!roomSnapshot.exists()) {
                throw new IllegalStateException("This room is no longer available.");
            }
            if (!"WAITING".equals(roomSnapshot.getString("status"))) {
                throw new IllegalStateException("This room has already started or closed.");
            }

            com.google.firebase.firestore.QuerySnapshot currentMembers =
                    transaction.get(roomRef.collection("members"));
            long maxPlayers = roomSnapshot.getLong("maxPlayers") == null
                    ? 12L : roomSnapshot.getLong("maxPlayers");
            boolean alreadyMember = false;
            for (com.google.firebase.firestore.QueryDocumentSnapshot existingMember
                    : currentMembers.getDocuments()) {
                if (user.getUid().equals(existingMember.getId())) {
                    alreadyMember = true;
                    break;
                }
            }
            if (currentMembers.size() >= maxPlayers && !alreadyMember) {
                throw new IllegalStateException("This room is full.");
            }

            com.google.firebase.firestore.DocumentSnapshot memberSnapshot = transaction.get(memberRef);
            if (!memberSnapshot.exists()) {
                Map<String, Object> member = new HashMap<>();
                member.put("uid", user.getUid());
                member.put("displayName", playerName);
                member.put("role", "PLAYER");
                member.put("joinedAt", FieldValue.serverTimestamp());
                transaction.set(memberRef, member);
            }
            return roomId;
        }).addOnSuccessListener(roomId -> callback.onSuccess((String) roomId, code))
          .addOnFailureListener(callback::onError);
    }

    public void startRoom(String roomId, RoomCallback callback) {
        FirebaseUser user;
        try { user = requireUser(); } catch (Exception error) { callback.onError(error); return; }
        final String uid = user.getUid();
        DocumentReference roomRef = db.collection("rooms").document(roomId);
        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot room = transaction.get(roomRef);
            if (!room.exists()) throw new IllegalStateException("This room no longer exists.");
            if (!uid.equals(room.getString("hostUid"))) throw new IllegalStateException("Only the host can start this game.");
            if (!"WAITING".equals(room.getString("status"))) throw new IllegalStateException("This room is not waiting to start.");
            com.google.firebase.firestore.QuerySnapshot members = transaction.get(roomRef.collection("members"));
            String gameType = room.getString("gameType");
            int minimumPlayers = "Imposter".equalsIgnoreCase(gameType) ? 4
                    : "Barf Pani".equalsIgnoreCase(gameType) ? 3 : 2;
            if (members.size() < minimumPlayers) {
                String requirement = "Imposter".equalsIgnoreCase(gameType)
                        ? "Imposter needs a host moderator plus at least three players."
                        : "Barf Pani needs a host moderator plus at least two players.";
                throw new IllegalStateException(requirement);
            }
            transaction.update(roomRef, "status", "IN_PROGRESS", "startedAt", FieldValue.serverTimestamp());
            return null;
        }).addOnSuccessListener(unused -> callback.onSuccess(roomId, ""))
          .addOnFailureListener(callback::onError);
    }

    public void leaveRoom(String roomId, RoomCallback callback) {
        FirebaseUser user;
        try { user = requireUser(); } catch (Exception error) { callback.onError(error); return; }
        final String uid = user.getUid();
        DocumentReference roomRef = db.collection("rooms").document(roomId);
        DocumentReference memberRef = roomRef.collection("members").document(uid);
        DocumentReference voteRef = roomRef.collection("votes").document(uid);
        db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentSnapshot room = transaction.get(roomRef);
            if (!room.exists()) return null;
            if (uid.equals(room.getString("hostUid"))) {
                transaction.update(roomRef, "status", "CLOSED", "closedAt", FieldValue.serverTimestamp());
            } else {
                com.google.firebase.firestore.DocumentSnapshot member = transaction.get(memberRef);
                com.google.firebase.firestore.DocumentSnapshot vote = transaction.get(voteRef);
                if (member.exists()) transaction.delete(memberRef);
                if (vote.exists()) {
                    transaction.delete(voteRef);
                    Object gameStateValue = room.get("gameState");
                    if (gameStateValue instanceof Map) {
                        Object phaseValue = ((Map<?, ?>) gameStateValue).get("phase");
                        if ("VOTING".equals(phaseValue)) {
                            transaction.update(roomRef, "gameState.votesSubmitted", FieldValue.increment(-1));
                        }
                    }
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
                            members.add(document.getData());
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
