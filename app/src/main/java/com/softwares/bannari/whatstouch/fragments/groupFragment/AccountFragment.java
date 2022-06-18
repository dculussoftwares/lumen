package com.softwares.bannari.whatstouch.fragments.groupFragment;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.google.android.gms.tasks.Task;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.activity.MyGroupsActivity;

public class AccountFragment extends Fragment {

    GoogleSignInOptions googleSignInOptions;
    GoogleSignInClient googleSignInClient;
    ImageView googleSignInImage, userProfileImage;
    LinearLayout signInLinearLayout;
    LinearLayout afterSignInLinearLayout, userLoggerOutLinearLayout;
    TextView userNameWithWelcomeMessage;
    private Button myGroupBtn, creatNewGroupBtn;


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


        myGroupBtn = view.findViewById(R.id.my_groups_btn);
        creatNewGroupBtn = view.findViewById(R.id.create_new_grp_btn);


        googleSignInOptions = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("201657331591-pga8alf7kt3vfh16frq682jeodpoiep4.apps.googleusercontent.com")
                .requestEmail()
//                .requestServerAuthCode("201657331591-pga8alf7kt3vfh16frq682jeodpoiep4.apps.googleusercontent.com", true)
                .build();


        googleSignInClient = GoogleSignIn.getClient(requireContext(), googleSignInOptions);


        myGroupBtn.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), MyGroupsActivity.class);
            intent.putExtra("option", "MyGroup");
            startActivity(intent);
        });

        creatNewGroupBtn.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), MyGroupsActivity.class);
            intent.putExtra("option", "CreateGroup");
            startActivity(intent);
        });


    }


    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        GoogleSignInAccount googleSignInAccount = GoogleSignIn.getLastSignedInAccount(requireContext());
        if (googleSignInAccount != null && !googleSignInAccount.isExpired()) {
            showMyAccountOptionsUI();

        } else {
            showSignUI();
        }


        googleSignInImage.setOnClickListener(v -> processSignIn());
        userLoggerOutLinearLayout.setOnClickListener(v -> googleSignInClient.signOut().addOnCompleteListener(task -> {
            Log.i("Mur", "Signed out...");
            Toast.makeText(getContext(), "Signed out successfully", Toast.LENGTH_LONG).show();
            showSignUI();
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

        if (googleSignInAccount != null && !googleSignInAccount.isExpired()) {
            String welcomeWithUserName = requireActivity().getString(R.string.welcome) + " " + googleSignInAccount.getDisplayName();
            userNameWithWelcomeMessage.setText(welcomeWithUserName);


            if (googleSignInAccount.getPhotoUrl() != null) {
                Glide.with(requireContext())
                        .load(googleSignInAccount.getPhotoUrl().toString())
                        .circleCrop()
                        .into(userProfileImage);
            }


            if (googleSignInAccount.getIdToken() != null) {

                Log.i("Token**", googleSignInAccount.getIdToken());

            } else {
                Log.i("Mur", "it is null");
            }
        }
    }


    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100) {
            Task<GoogleSignInAccount> accountTask = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = accountTask.getResult(ApiException.class);
                showMyAccountOptionsUI();

            } catch (ApiException exception) {
                Toast.makeText(getContext(), "Error while signing on Activity result", Toast.LENGTH_LONG).show();
            }


        }
        Log.i("Sivams", String.valueOf(resultCode));

    }


    private void showSignUI() {
        signInLinearLayout.setVisibility(View.VISIBLE);
        afterSignInLinearLayout.setVisibility(View.GONE);

    }

    private void showMyAccountOptionsUI() {
        signInLinearLayout.setVisibility(View.GONE);
        afterSignInLinearLayout.setVisibility(View.VISIBLE);
    }
}
