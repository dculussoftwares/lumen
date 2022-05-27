package com.softwares.bannari.whatstouch.fragments.groupFragment;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GithubAuthProvider;
import com.softwares.bannari.whatstouch.R;

import java.util.Objects;

public class AccountFragment extends Fragment {

    GoogleSignInOptions googleSignInOptions;
    GoogleSignInClient googleSignInClient;
    ImageView googleSignInImage, userProfileImage;
    LinearLayout signInLinearLayout;
    LinearLayout afterSignInLinearLayout, userLoggerOutLinearLayout;
    TextView userNameWithWelcomeMessage;
    private FirebaseAuth firebaseAuth;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_accounts, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        googleSignInImage = requireActivity().findViewById(R.id.google_sign_icon);
        signInLinearLayout = requireActivity().findViewById(R.id.sign_in_linear_layout);
        afterSignInLinearLayout = requireActivity().findViewById(R.id.after_sign_in_linear_layout);
        userLoggerOutLinearLayout = requireActivity().findViewById(R.id.user_logger_out_linear_layout);
        userNameWithWelcomeMessage = requireActivity().findViewById(R.id.user_name_with_welcome_message);
        userProfileImage = requireActivity().findViewById(R.id.user_image);

        googleSignInOptions = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("1026930797786-ufv9510dres5mlinnvmhd3bfu804rtci.apps.googleusercontent.com")
                .requestEmail()
                .build();

        googleSignInClient = GoogleSignIn.getClient(requireContext(), googleSignInOptions);
        firebaseAuth = FirebaseAuth.getInstance();

    }


    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        GoogleSignInAccount googleSignInAccount = GoogleSignIn.getLastSignedInAccount(requireContext());
        if (googleSignInAccount != null) {
            showMyAccountUI();

        } else {
            showSignUI();
        }


        googleSignInImage.setOnClickListener(v -> processSignIn());
        userLoggerOutLinearLayout.setOnClickListener(v -> googleSignInClient.signOut().addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                FirebaseAuth.getInstance().signOut();

                Log.i("Mur", "Signed out...");
                Toast.makeText(getContext(), "Signed out successfully", Toast.LENGTH_LONG).show();
                showSignUI();

            }
        }));
    }

    private void processSignIn() {
        Intent intent = googleSignInClient.getSignInIntent();
        startActivityForResult(intent, 100);

    }

    @Override
    public void onResume() {
        super.onResume();
        GoogleSignInAccount googleSignInAccount = GoogleSignIn.getLastSignedInAccount(requireContext());

        if (googleSignInAccount != null) {
            String welcomeWithUserName = requireActivity().getString(R.string.welcome) + " " + googleSignInAccount.getDisplayName();
            userNameWithWelcomeMessage.setText(welcomeWithUserName);


            if (googleSignInAccount.getPhotoUrl() != null) {
                Glide.with(requireContext())
                        .load(googleSignInAccount.getPhotoUrl().toString())
                        .circleCrop()
                        .into(userProfileImage);
            }

            if (googleSignInAccount.getIdToken() != null) {
                Log.i("Mur", googleSignInAccount.getIdToken());
            } else {
                Log.i("Mur", "it is null");
            }

//            AuthCredential firebaseCredential = GoogleAuthProvider.getCredential(idToken, null);
//            mAuth.signInWithCredential(firebaseCredential)
//                    .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
//                        @Override
//                        public void onComplete(@NonNull Task<AuthResult> task) {
//                            if (task.isSuccessful()) {
//                                // Sign in success, update UI with the signed-in user's information
//                                Log.d(TAG, "signInWithCredential:success");
//                                FirebaseUser user = mAuth.getCurrentUser();
//                                updateUI(user);
//                            } else {
//                                // If sign in fails, display a message to the user.
//                                Log.w(TAG, "signInWithCredential:failure", task.getException());
//                                updateUI(null);
//                            }
//                        }
//                    });

        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100) {
            Task<GoogleSignInAccount> accountTask = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = accountTask.getResult(ApiException.class);
                firebaseAuthWithGoogleAccount(account);

                showMyAccountUI();

            } catch (ApiException exception) {
                Toast.makeText(getContext(), "Error while signing on Activity result", Toast.LENGTH_LONG).show();
            }


        }
    }

    private void firebaseAuthWithGoogleAccount(GoogleSignInAccount account) {
        AuthCredential credential = GithubAuthProvider.getCredential(Objects.requireNonNull(account.getIdToken()));
        firebaseAuth.signInWithCredential(credential)
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult authResult) {
                        Toast.makeText(getContext(), "Sucessfully signed in", Toast.LENGTH_LONG).show();
                        Log.i("SivZ", "on Sucess");
                        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
//               GetTokenResult gt= firebaseUser.getIdToken(false);
                        Log.i("SivZ", firebaseUser.getUid());
                        Log.i("SivZ", firebaseUser.getEmail());

                        if (authResult.getAdditionalUserInfo().isNewUser()) {
                            Log.i("SivZ", "Account created");
                        } else {
                            Log.i("SivZ", "No Account created");
                        }
                    }

                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Toast.makeText(getContext(), "Login failure", Toast.LENGTH_LONG).show();
                        Log.i("SivZ", "Login failure");
//                        Log.i("SivZ", e.printStackTrace());
                    }
                });


    }

    private void showSignUI() {
        signInLinearLayout.setVisibility(View.VISIBLE);
        afterSignInLinearLayout.setVisibility(View.GONE);

    }

    private void showMyAccountUI() {
        signInLinearLayout.setVisibility(View.GONE);
        afterSignInLinearLayout.setVisibility(View.VISIBLE);
    }
}
