package com.example.projectsync;

import android.app.Activity;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

/**
 * Google Sign-In with Credential Manager, then Firebase Authentication.
 * Shared by LoginActivity, ChooseRoleActivity and both home screens.
 */
final class GoogleAuth {

    interface Callback {
        void onSignedIn(FirebaseUser user);
        void onCancelled();
        void onError(String message);
    }

    private GoogleAuth() { }

    /** Shows the Google account picker, then signs the chosen account in to Firebase. */
    static void signIn(Activity activity, Callback callback) {
        String webClientId = webClientId(activity);
        if (webClientId == null) {
            callback.onError("Google Sign-In isn't set up yet. Enable Google in Firebase "
                    + "Authentication and download the new google-services.json.");
            return;
        }

        GetSignInWithGoogleOption googleOption =
                new GetSignInWithGoogleOption.Builder(webClientId).build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build();

        CredentialManager.create(activity).getCredentialAsync(
                activity,
                request,
                null,
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        String idToken = googleIdToken(response.getCredential());
                        if (idToken == null) {
                            callback.onError("Google didn't return an account");
                            return;
                        }
                        AuthCredential firebaseCredential =
                                GoogleAuthProvider.getCredential(idToken, null);
                        FirebaseAuth.getInstance()
                                .signInWithCredential(firebaseCredential)
                                .addOnSuccessListener(result -> callback.onSignedIn(result.getUser()))
                                .addOnFailureListener(e ->
                                        callback.onError("Google sign-in failed: " + e.getMessage()));
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (e instanceof GetCredentialCancellationException) {
                            callback.onCancelled(); // user closed the account picker
                        } else {
                            callback.onError("Google sign-in failed: " + e.getMessage());
                        }
                    }
                });
    }

    /** Signs out of Firebase and Google, then opens the login screen. */
    static void logout(Activity activity) {
        FirebaseAuth.getInstance().signOut();
        CredentialManager.create(activity).clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                null,
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override public void onResult(Void unused) { }
                    @Override public void onError(@NonNull ClearCredentialException e) { }
                });

        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }

    private static String googleIdToken(Credential credential) {
        if (credential instanceof CustomCredential
                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            return GoogleIdTokenCredential.createFrom(credential.getData()).getIdToken();
        }
        return null;
    }

    /**
     * The web client ID comes from google-services.json once Google is enabled in Firebase.
     * Looked up by name so the app still builds before that is done.
     */
    private static String webClientId(Activity activity) {
        int id = activity.getResources().getIdentifier(
                "default_web_client_id", "string", activity.getPackageName());
        return id == 0 ? null : activity.getString(id);
    }
}
