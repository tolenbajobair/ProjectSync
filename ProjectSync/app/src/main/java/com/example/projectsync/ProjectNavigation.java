package com.example.projectsync;

import android.app.Activity;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Connects the shared bottom bar to the main screens for the signed-in role. */
final class ProjectNavigation {

    private static final String EXTRA_INNOVATOR = "projectNavigationInnovator";

    private ProjectNavigation() { }

    static ChatUnread bind(AppCompatActivity activity, int currentTab) {
        return bind(activity, currentTab, activity.getIntent().getBooleanExtra(EXTRA_INNOVATOR, false));
    }

    static ChatUnread bind(AppCompatActivity activity, int currentTab, boolean isInnovator) {
        int insetTypes = WindowInsetsCompat.Type.systemBars();
        if (currentTab == R.id.nav_search || currentTab == R.id.nav_submit) {
            insetTypes |= WindowInsetsCompat.Type.ime();
        }
        final int appliedInsetTypes = insetTypes;
        ViewCompat.setOnApplyWindowInsetsListener(activity.findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(appliedInsetTypes);
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        BottomNavigationView bar = activity.findViewById(R.id.projectNavigation);
        bar.getMenu().findItem(R.id.nav_submit).setVisible(isInnovator);
        bar.setSelectedItemId(currentTab);
        ChatUnread unread = new ChatUnread(activity, bar);
        activity.getLifecycle().addObserver(unread);
        bar.setOnItemSelectedListener(item -> {
            int destination = item.getItemId();
            if (destination == currentTab) return true;

            if (destination == R.id.nav_feed) {
                activity.finish();
                return false;
            }

            Class<? extends Activity> screen;
            if (destination == R.id.nav_search) {
                screen = SearchActivity.class;
            } else if (destination == R.id.nav_chat) {
                screen = ChatListActivity.class;
            } else if (destination == R.id.nav_submit && isInnovator) {
                screen = SubmitProjectActivity.class;
            } else {
                return false;
            }

            Intent intent = new Intent(activity, screen);
            intent.putExtra(EXTRA_INNOVATOR, isInnovator);
            activity.startActivity(intent);
            // Keep Feed underneath the selected top-level screen for Back and successful submissions.
            if (currentTab != R.id.nav_feed) activity.finish();
            return false;
        });
        return unread;
    }
}
