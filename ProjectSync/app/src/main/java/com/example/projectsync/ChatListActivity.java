package com.example.projectsync;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SimpleAdapter;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ChatListActivity extends AppCompatActivity {

    private final List<Map<String, String>> rows = new ArrayList<>();
    private Set<String> unreadThreads = Collections.emptySet();
    private SimpleAdapter adapter;
    private ProgressBar progress;
    private TextView status;
    private ListenerRegistration registration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat_list);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        progress = findViewById(R.id.chatListProgress);
        status = findViewById(R.id.chatListStatus);
        adapter = new SimpleAdapter(this, rows, R.layout.item_chat_thread,
                new String[]{"title", "preview"}, new int[]{android.R.id.text1, android.R.id.text2}) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                View badge = row.findViewById(R.id.unreadChatBadge);
                boolean unread = unreadThreads.contains(rows.get(position).get("id"));
                badge.setVisibility(unread ? View.VISIBLE : View.GONE);
                return row;
            }
        };
        ProjectNavigation.bind(this, R.id.nav_chat).setUnreadListener(unread -> {
            unreadThreads = unread;
            adapter.notifyDataSetChanged();
        });
        ListView list = findViewById(R.id.chatThreads);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra(ChatActivity.EXTRA_THREAD_ID, rows.get(position).get("id"));
            startActivity(intent);
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (current == null) {
            finish();
            return;
        }

        String uid = current.getUid();
        progress.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        status.setVisibility(View.GONE);
        registration = FirebaseFirestore.getInstance().collection(ChatStore.THREADS)
                .whereArrayContains("participantIds", uid)
                .addSnapshotListener((snapshot, error) -> {
                    progress.setVisibility(View.GONE);
                    rows.clear();
                    if (error != null) {
                        status.setText(R.string.could_not_load_chats);
                    } else {
                        List<DocumentSnapshot> threads = snapshot == null
                                ? new ArrayList<>() : new ArrayList<>(snapshot.getDocuments());
                        threads.sort((first, second) -> Long.compare(updatedAt(second), updatedAt(first)));
                        for (DocumentSnapshot thread : threads) {
                            Map<String, String> row = new HashMap<>();
                            row.put("id", thread.getId());
                            row.put("title", thread.getString("title"));
                            String preview = thread.getString("lastMessage");
                            String otherName = thread.getString(thread.getId().endsWith(":" + uid)
                                    ? "innovatorName" : "companyName");
                            if (preview == null || preview.isEmpty()) preview = getString(R.string.no_messages_yet);
                            row.put("preview", otherName == null || otherName.isEmpty() ? preview
                                    : getString(R.string.chat_preview, otherName, preview));
                            rows.add(row);
                        }
                        status.setText(R.string.no_chats_yet);
                    }
                    adapter.notifyDataSetChanged();
                    status.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    private long updatedAt(DocumentSnapshot thread) {
        Timestamp timestamp = thread.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return timestamp == null ? 0 : timestamp.toDate().getTime();
    }

    @Override
    protected void onStop() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
        super.onStop();
    }
}
