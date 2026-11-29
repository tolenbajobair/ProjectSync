package com.example.projectsync;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.List;

public class ChatActivity extends AppCompatActivity {

    public static final String EXTRA_THREAD_ID = "threadId";

    private DocumentReference thread;
    private ListenerRegistration threadRegistration, messageRegistration;
    private MaterialToolbar toolbar;
    private ListView list;
    private ArrayAdapter<DocumentSnapshot> adapter;
    private ProgressBar progress;
    private TextView status;
    private TextInputEditText input;
    private Button send;
    private String uid;
    private boolean threadReady, sending;
    private String latestMessageId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        String threadId = getIntent().getStringExtra(EXTRA_THREAD_ID);
        if (current == null || threadId == null || threadId.isEmpty()) {
            finish();
            return;
        }
        uid = current.getUid();
        thread = FirebaseFirestore.getInstance().collection(ChatStore.THREADS).document(threadId);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        progress = findViewById(R.id.messageProgress);
        status = findViewById(R.id.messageStatus);
        input = findViewById(R.id.messageInput);
        send = findViewById(R.id.sendMessage);
        send.setOnClickListener(v -> sendMessage());

        list = findViewById(R.id.messages);
        adapter = new ArrayAdapter<DocumentSnapshot>(this, R.layout.item_chat_message) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = convertView == null
                        ? getLayoutInflater().inflate(R.layout.item_chat_message, parent, false) : convertView;
                DocumentSnapshot message = getItem(position);
                if (message == null) return row;
                boolean mine = uid.equals(message.getString("senderId"));
                TextView bubble = row.findViewById(R.id.messageBubble);
                bubble.setText(message.getString("text"));
                bubble.setBackgroundResource(mine ? R.drawable.chat_bubble_sent : R.drawable.chat_bubble_received);
                FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) bubble.getLayoutParams();
                params.gravity = mine ? Gravity.END : Gravity.START;
                bubble.setLayoutParams(params);
                return row;
            }
        };
        adapter.setNotifyOnChange(false);
        list.setAdapter(adapter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (thread == null) return;
        progress.setVisibility(adapter.isEmpty() ? View.VISIBLE : View.GONE);
        status.setVisibility(View.GONE);
        send.setEnabled(false);
        threadRegistration = thread.addSnapshotListener((snapshot, error) -> {
            threadReady = error == null && snapshot != null && snapshot.exists();
            send.setEnabled(threadReady && !sending);
            if (threadReady) {
                toolbar.setTitle(snapshot.getString("title"));
                latestMessageId = snapshot.getString("lastMessageId");
                markReadIfShown();
            } else {
                showMessages(Collections.emptyList(), R.string.could_not_open_chat);
            }
        });
        messageRegistration = thread.collection(ChatStore.MESSAGES).orderBy("createdAt")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        showMessages(Collections.emptyList(), R.string.could_not_load_messages);
                    } else {
                        showMessages(snapshot == null ? Collections.emptyList()
                                : snapshot.getDocuments(), R.string.no_messages_yet);
                    }
                });
    }

    private void showMessages(List<DocumentSnapshot> messages, int emptyMessage) {
        progress.setVisibility(View.GONE);
        boolean followLatest = adapter.isEmpty()
                || list.getLastVisiblePosition() >= adapter.getCount() - 1;
        adapter.setNotifyOnChange(false);
        adapter.clear();
        adapter.addAll(messages);
        adapter.notifyDataSetChanged();
        markReadIfShown();
        if (followLatest && !messages.isEmpty()) list.setSelection(messages.size() - 1);
        status.setText(emptyMessage);
        status.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void markReadIfShown() {
        if (!threadReady || latestMessageId == null) return;
        for (int index = adapter.getCount() - 1; index >= 0; index--) {
            DocumentSnapshot message = adapter.getItem(index);
            if (message != null && latestMessageId.equals(message.getId())) {
                ChatUnread.markRead(this, uid, thread.getId(), latestMessageId);
                return;
            }
        }
    }

    private void sendMessage() {
        String text = input.getText() == null ? "" : input.getText().toString().trim();
        if (text.isEmpty() || sending || !threadReady) return;
        sending = true;
        String draft = input.getText().toString();
        input.setText("");
        send.setEnabled(false);
        ChatStore.send(thread, uid, text).addOnCompleteListener(result -> {
            if (isDestroyed()) return;
            sending = false;
            send.setEnabled(threadReady);
            if (!result.isSuccessful()) {
                if (input.length() == 0) input.setText(draft);
                Toast.makeText(this, R.string.could_not_send_message, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onStop() {
        threadReady = false;
        if (threadRegistration != null) {
            threadRegistration.remove();
            threadRegistration = null;
        }
        if (messageRegistration != null) {
            messageRegistration.remove();
            messageRegistration = null;
        }
        super.onStop();
    }
}
