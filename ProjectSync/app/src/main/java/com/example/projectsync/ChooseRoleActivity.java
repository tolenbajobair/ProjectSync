package com.example.projectsync;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

/**
 * Shown once, the first time someone signs in with Google.
 * Google gives us the name and email but not the role, so the user picks it here
 * and we save the same users/{uid} profile that RegisterActivity saves.
 */
public class ChooseRoleActivity extends AppCompatActivity {

    private TextInputLayout nameLayout;
    private TextInputEditText nameInput;
    private RadioGroup roleGroup;
    private TextView roleError;
    private Button continueButton;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_choose_role);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (current == null) {
            GoogleAuth.logout(this);
            return;
        }

        // 1. Find the views
        nameLayout = findViewById(R.id.nameLayout);
        nameInput = findViewById(R.id.nameInput);
        roleGroup = findViewById(R.id.roleGroup);
        roleError = findViewById(R.id.roleError);
        continueButton = findViewById(R.id.continueButton);
        progress = findViewById(R.id.progress);
        TextView emailText = findViewById(R.id.emailText);

        // 2. Fill in what Google already told us
        if (current.getDisplayName() != null) nameInput.setText(current.getDisplayName());
        emailText.setText(current.getEmail());

        // 3. Continue saves the profile; Cancel or Back signs out
        continueButton.setOnClickListener(v -> attemptSave(current));
        findViewById(R.id.cancelButton).setOnClickListener(v -> GoogleAuth.logout(this));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                GoogleAuth.logout(ChooseRoleActivity.this);
            }
        });
    }

    private void attemptSave(FirebaseUser firebaseUser) {
        String name = nameInput.getText() == null ? "" : nameInput.getText().toString().trim();

        String role = null;
        if (roleGroup.getCheckedRadioButtonId() == R.id.roleInnovator) role = User.ROLE_INNOVATOR;
        if (roleGroup.getCheckedRadioButtonId() == R.id.roleCompany) role = User.ROLE_COMPANY;

        // 4. Validate, same rules as registration
        nameLayout.setError(null);
        roleError.setVisibility(View.GONE);
        boolean ok = true;
        if (name.isEmpty()) {
            nameLayout.setError("Enter your name");
            ok = false;
        }
        if (role == null) {
            roleError.setVisibility(View.VISIBLE);
            ok = false;
        }
        if (!ok) return;

        // 5. Save name + role to users, exactly like RegisterActivity
        setLoading(true);
        final String chosenRole = role;
        User user = new User(firebaseUser.getUid(), name, firebaseUser.getEmail(), chosenRole);
        FirebaseDatabase.getInstance().getReference("users")
                .child(user.getUid())
                .setValue(user)
                .addOnSuccessListener(unused -> goHome(chosenRole))
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Could not save profile: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void goHome(String role) {
        Class<?> home = User.ROLE_COMPANY.equals(role)
                ? CompanyHomeActivity.class
                : InnovatorHomeActivity.class;
        Intent intent = new Intent(this, home);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        continueButton.setEnabled(!loading);
    }
}
