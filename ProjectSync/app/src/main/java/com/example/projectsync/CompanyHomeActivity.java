package com.example.projectsync;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;

public class CompanyHomeActivity extends AppCompatActivity {

    private ProjectFeed feed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_company_home);

        // Feed
        feed = new ProjectFeed(this);
        feed.start();

        // Tabs: first = all projects, second = projects this company adopted
        TabLayout tabs = findViewById(R.id.feedTabs);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                feed.setFilter(tab.getPosition() == 0
                        ? ProjectFeed.Filter.ALL
                        : ProjectFeed.Filter.ADOPTED_BY_ME);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        ProjectNavigation.bind(this, R.id.nav_feed, false);

        // Logout (also clears the Google account choice)
        findViewById(R.id.logoutButton).setOnClickListener(v -> GoogleAuth.logout(this));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (feed != null) feed.stop();
    }
}