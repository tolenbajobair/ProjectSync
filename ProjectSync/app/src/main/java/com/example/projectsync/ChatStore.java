package com.example.projectsync;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

final class ChatStore {

    static final String THREADS = "threads";
    static final String MESSAGES = "messages";

    private ChatStore() { }

    static Task<String> open(Project project, String companyId, String companyName) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String threadId = project.getId() + ":" + companyId;
        DocumentReference thread = db.collection(THREADS).document(threadId);
        return db.runTransaction(transaction -> {
            if (!transaction.get(thread).exists()) {
                Map<String, Object> data = new HashMap<>();
                data.put("projectId", project.getId());
                data.put("title", project.getTitle());
                data.put("companyName", companyName == null ? "" : companyName);
                data.put("innovatorName", project.getAuthorName() == null ? "" : project.getAuthorName());
                data.put("participantIds", Arrays.asList(companyId, project.getAuthorId()));
                data.put("lastMessage", "");
                data.put("updatedAt", FieldValue.serverTimestamp());
                transaction.set(thread, data);
            }
            return threadId;
        });
    }

    static Task<Void> send(DocumentReference thread, String senderId, String text) {
        Map<String, Object> message = new HashMap<>();
        message.put("text", text);
        message.put("senderId", senderId);
        message.put("createdAt", FieldValue.serverTimestamp());

        WriteBatch batch = thread.getFirestore().batch();
        DocumentReference messageRef = thread.collection(MESSAGES).document();
        batch.set(messageRef, message);
        batch.update(thread, "lastMessage", text, "updatedAt", FieldValue.serverTimestamp(),
                "lastMessageId", messageRef.getId());
        return batch.commit();
    }
}
