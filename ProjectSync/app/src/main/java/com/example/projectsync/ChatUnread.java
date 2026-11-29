package com.example.projectsync;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Tracks unread incoming messages for the chat list and the bottom navigation on this device. */
final class ChatUnread implements DefaultLifecycleObserver {

    private final BottomNavigationView navigation;
    private final SharedPreferences readMessages;
    private final Map<String, String> unreadMessages = new HashMap<>();
    private Consumer<Set<String>> unreadListener;
    private ListenerRegistration registration;
    private int snapshotVersion;

    ChatUnread(AppCompatActivity activity, BottomNavigationView navigation) {
        this.navigation = navigation;
        readMessages = readMessages(activity);
    }

    void setUnreadListener(Consumer<Set<String>> listener) {
        unreadListener = listener;
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();

        registration = FirebaseFirestore.getInstance().collection(ChatStore.THREADS)
                .whereArrayContains("participantIds", uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) return;
                    int version = ++snapshotVersion;
                    Map<String, String> candidates = new HashMap<>();
                    for (DocumentSnapshot thread : snapshot.getDocuments()) {
                        String id = thread.getId();
                        String lastMessageId = thread.getString("lastMessageId");
                        if (lastMessageId != null && !lastMessageId.equals(
                                readMessages.getString(readKey(uid, id), null))) {
                            candidates.put(id, lastMessageId);
                        }
                    }
                    unreadMessages.entrySet().removeIf(entry ->
                            !entry.getValue().equals(candidates.get(entry.getKey())));
                    updateIndicators();

                    for (DocumentSnapshot thread : snapshot.getDocuments()) {
                        String id = thread.getId();
                        String lastMessageId = candidates.get(id);
                        if (lastMessageId == null || unreadMessages.containsKey(id)) continue;

                        thread.getReference().collection(ChatStore.MESSAGES).document(lastMessageId).get()
                                .addOnSuccessListener(message -> {
                                    String sender = message.getString("senderId");
                                    if (version == snapshotVersion && sender != null && !uid.equals(sender)
                                            && !lastMessageId.equals(readMessages.getString(readKey(uid, id), null))) {
                                        unreadMessages.put(id, lastMessageId);
                                        updateIndicators();
                                    }
                                });
                    }
                });
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        snapshotVersion++;
        if (registration != null) {
            registration.remove();
            registration = null;
        }
        unreadMessages.clear();
        updateIndicators();
    }

    private void updateIndicators() {
        if (unreadMessages.isEmpty()) {
            navigation.removeBadge(R.id.nav_chat);
        } else {
            navigation.getOrCreateBadge(R.id.nav_chat)
                    .setContentDescriptionNumberless(navigation.getResources().getString(R.string.unread_chat_messages));
        }
        if (unreadListener != null) unreadListener.accept(new HashSet<>(unreadMessages.keySet()));
    }

    static void markRead(Context context, String uid, String threadId, String messageId) {
        readMessages(context).edit().putString(readKey(uid, threadId), messageId).apply();
    }

    private static SharedPreferences readMessages(Context context) {
        return context.getSharedPreferences("chat_last_read", Context.MODE_PRIVATE);
    }

    private static String readKey(String uid, String threadId) {
        return uid + "/" + threadId;
    }
}
