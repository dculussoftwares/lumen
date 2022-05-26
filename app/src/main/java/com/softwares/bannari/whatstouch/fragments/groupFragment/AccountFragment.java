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
import com.google.android.gms.tasks.Task;
import com.softwares.bannari.whatstouch.R;

public class AccountFragment extends Fragment {

    GoogleSignInOptions googleSignInOptions;
    GoogleSignInClient googleSignInClient;
    ImageView googleSignInImage, userProfileImage;
    LinearLayout signInLinearLayout;
    LinearLayout afterSignInLinearLayout, userLoggerOutLinearLayout;
    TextView userNameWithWelcomeMessage;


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
        googleSignInOptions = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail().requestProfile().build();
        googleSignInClient = GoogleSignIn.getClient(requireContext(), googleSignInOptions);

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
        userLoggerOutLinearLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                googleSignInAccount.getAccount();
                googleSignInClient.signOut().addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {

                        Log.i("Mur", "Signed out...");
                        Toast.makeText(getContext(), "Signed out successfully", Toast.LENGTH_LONG).show();
                        showSignUI();

                    }
                });
            }
        });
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

        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                task.getResult(ApiException.class);
                showMyAccountUI();

            } catch (ApiException exception) {
                Toast.makeText(getContext(), "Error while signing", Toast.LENGTH_LONG).show();
            }

            GoogleSignInAccount googleSignInAccount = GoogleSignIn.getLastSignedInAccount(requireContext());

            if (googleSignInAccount != null) {
                Log.i("Mur", googleSignInAccount.getEmail());
                Log.i("Mur", googleSignInAccount.getDisplayName());
//                Log.i("Mur", googleSignInAccount.getPhotoUrl());
//                String welcomeWithUserName = requireActivity().getString(R.string.welcome) + " " + googleSignInAccount.getDisplayName();
//                userNameWithWelcomeMessage.setText(welcomeWithUserName);
            }

        }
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
