package com.example.projectsync;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class InnovatorHomeActivity extends AppCompatActivity {

    private ProjectFeed feed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_innovator_home);

        // Feed
        feed = new ProjectFeed(this);
        feed.start();

        ProjectNavigation.bind(this, R.id.nav_feed, true);

        // Logout (also clears the Google account choice)
        findViewById(R.id.logoutButton).setOnClickListener(v -> GoogleAuth.logout(this));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (feed != null) feed.stop();
    }
}