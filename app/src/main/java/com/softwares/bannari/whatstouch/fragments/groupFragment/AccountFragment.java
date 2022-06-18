package com.softwares.bannari.whatstouch.fragments.groupFragment;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.github.ybq.android.spinkit.style.Wave;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GithubAuthProvider;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.activity.MyGroupsActivity;
import com.softwares.bannari.whatstouch.adapters.MyGroupsAdapter;
import com.softwares.bannari.whatstouch.adapters.TagsAutoCompleteAdapter;
import com.softwares.bannari.whatstouch.api.APIClient;
import com.softwares.bannari.whatstouch.api.APIInterface;
import com.softwares.bannari.whatstouch.api.ConnectionsResponseModel;
import com.softwares.bannari.whatstouch.groups.models.CategoriesResponse;
import com.softwares.bannari.whatstouch.groups.models.CreateGroupRequestBody;
import com.softwares.bannari.whatstouch.groups.models.CreateGroupResponseModel;
import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;
import com.softwares.bannari.whatstouch.viewmodels.MyGroupsViewModel;
import com.softwares.bannari.whatstouch.viewmodels.TagsSearchViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AccountFragment extends Fragment {

    GoogleSignInOptions googleSignInOptions;
    GoogleSignInClient googleSignInClient;
    ImageView googleSignInImage, userProfileImage, chooseGroupImageView;
    LinearLayout signInLinearLayout;
    LinearLayout afterSignInLinearLayout, userLoggerOutLinearLayout;
    TextView userNameWithWelcomeMessage, postGroupCreateMessageTextView;
    private FirebaseAuth firebaseAuth;
    private Button createNewGroupBtn, cancelGroupCreation, chooseGroupImageBtn, addTagsFromAutoCompleteBtn, saveNewGroupBtn, myGroupBtn, creatNewGroupBtn;
    private NestedScrollView addGroupViewContainer, myGroupViewContainer;
    private MyGroupsAdapter myGroupsAdapter;
    private MyGroupsViewModel myGroupsViewModel;
    private TextInputEditText groupNameTextInputEditText, addGroupWhatsappLinkNameTextInputEditText, addGroupTelegramLinkNameTextInputEditText;
    private AutoCompleteTextView categoryAutoCompleteTextView, addGroupChooseTagsAutoComplete;
    private ChipGroup choosedTagsChipGroup;
    private ProgressBar accountLoadingView, addNewAccountLoadingSpinViewKit;
    ArrayList<String> choosedTags = new ArrayList<>();


    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        myGroupsAdapter = new MyGroupsAdapter(getContext());
        myGroupsViewModel = ViewModelProviders.of(this).get(MyGroupsViewModel.class);
        myGroupsViewModel.init();
        myGroupsViewModel.getMyGroupsResponseLiveData().observe(this, new Observer<GetAllGroupsResponse>() {
            @Override
            public void onChanged(GetAllGroupsResponse getAllGroupsResponse) {
                if (getAllGroupsResponse != null) {
                    myGroupsAdapter.setResult(getAllGroupsResponse.groups);
                }
            }
        });

//        setupAutoCompleteTextViewFromWebService();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_accounts, container, false);

        RecyclerView recyclerView = view.findViewById(R.id.my_group_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(myGroupsAdapter);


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
        createNewGroupBtn = requireActivity().findViewById(R.id.create_new_group_btn);
        addGroupViewContainer = requireActivity().findViewById(R.id.add_groups_view_container);
        myGroupViewContainer = requireActivity().findViewById(R.id.my_groups_view_containers);
        cancelGroupCreation = requireActivity().findViewById(R.id.cancel_group_creation);
        chooseGroupImageBtn = requireActivity().findViewById(R.id.choose_group_image);
        chooseGroupImageView = requireActivity().findViewById(R.id.group_detail_group_image_create);
        groupNameTextInputEditText = view.findViewById(R.id.add_group_grp_name);
        categoryAutoCompleteTextView = view.findViewById(R.id.add_group_grp_categories_auto_complete);
        addGroupWhatsappLinkNameTextInputEditText = view.findViewById(R.id.add_group_whatsapp_link_name);
        addGroupTelegramLinkNameTextInputEditText = view.findViewById(R.id.add_group_telegram_link_name);
        addGroupChooseTagsAutoComplete = view.findViewById(R.id.add_group_choose_tags_auto_complete);
        choosedTagsChipGroup = view.findViewById(R.id.choosed_group_tags_by_auto_complete);
        addTagsFromAutoCompleteBtn = view.findViewById(R.id.add_tags_from_auto_complete_btn);
        saveNewGroupBtn = view.findViewById(R.id.save_new_group);
        myGroupBtn = view.findViewById(R.id.my_groups_btn);
        creatNewGroupBtn = view.findViewById(R.id.create_new_grp_btn);
        postGroupCreateMessageTextView = view.findViewById(R.id.post_group_create_message);
        postGroupCreateMessageTextView.setVisibility(View.GONE);

        accountLoadingView = view.findViewById(R.id.account_loading_spin_view_kit);
        addNewAccountLoadingSpinViewKit = view.findViewById(R.id.add_new_account_loading_spin_view_kit);
        accountLoadingView.setIndeterminateDrawable(new Wave());
        addNewAccountLoadingSpinViewKit.setIndeterminateDrawable(new Wave());
        accountLoadingView.setVisibility(View.GONE);
        addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);


        googleSignInOptions = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
//                .requestIdToken("201657331591-pga8alf7kt3vfh16frq682jeodpoiep4.apps.googleusercontent.com")
                .requestEmail()
                .requestServerAuthCode("201657331591-pga8alf7kt3vfh16frq682jeodpoiep4.apps.googleusercontent.com", true)
                .build();

//        GoogleSignInAccount _currentUser;

        googleSignInClient = GoogleSignIn.getClient(requireContext(), googleSignInOptions);
        firebaseAuth = FirebaseAuth.getInstance();

        showInitialViewUI();

        chooseGroupImageBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ImagePicker.with(AccountFragment.this)

                        .crop(3f, 2f)
                        .compress(1024)
                        .maxResultSize(1080, 1080)
                        .start();
            }
        });
        ArrayList tagsList = new ArrayList();
//        TagsAutoCompleteAdapter tagsAutoCompleteAdapter = new TagsAutoCompleteAdapter(requireContext(), tagsList);

//        addGroupChooseTagsAutoComplete.setThreshold(1);
//        addGroupChooseTagsAutoComplete.setAdapter(tagsAutoCompleteAdapter);


        TagsSearchViewModel tagsSearchViewModel = ViewModelProviders.of(this).get(TagsSearchViewModel.class);

        addGroupChooseTagsAutoComplete.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() >= addGroupChooseTagsAutoComplete.getThreshold()) {
                    tagsSearchViewModel.searchTags(s.toString());
                }
            }
        });
        ArrayList<String> choosedTagsArrayList = new ArrayList<>();
        for (String tag : choosedTagsArrayList) {
            Chip c = new Chip(requireContext());
            c.setText(tag);
            choosedTagsChipGroup.addView(c);
        }

        addTagsFromAutoCompleteBtn.setOnClickListener(v -> {
            String selectedTags = addGroupChooseTagsAutoComplete.getText().toString();
            if (!choosedTagsArrayList.contains(selectedTags) && !selectedTags.equals("")) {
                choosedTagsArrayList.add(selectedTags);
                Chip c = new Chip(requireContext());
                c.setText(selectedTags);
                choosedTagsChipGroup.addView(c);
            }
            addGroupChooseTagsAutoComplete.setText("");
        });

        addGroupChooseTagsAutoComplete.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String selectedTag = (String) addGroupChooseTagsAutoComplete.getAdapter().getItem(position);
                choosedTagsArrayList.add(selectedTag);
                Chip c = new Chip(requireContext());
                c.setText(selectedTag);
                choosedTagsChipGroup.addView(c);
            }
        });


        tagsSearchViewModel.getTagSearchLiveData().observe(requireActivity(), tagSearchResponse -> {
            TagsAutoCompleteAdapter tagsAutoCompleteAdapter = new TagsAutoCompleteAdapter(requireContext(), tagSearchResponse.tags);
            addGroupChooseTagsAutoComplete.setAdapter(tagsAutoCompleteAdapter);
            addGroupChooseTagsAutoComplete.showDropDown();
        });


        saveNewGroupBtn.setOnClickListener(new View.OnClickListener() {
            @RequiresApi(api = Build.VERSION_CODES.M)
            @Override
            public void onClick(View v) {
                validateNewGroupCreation();
            }
        });

        myGroupBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getActivity(), MyGroupsActivity.class);
                intent.putExtra("option", "MyGroup");
                startActivity(intent);
            }
        });

        creatNewGroupBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(getActivity(), MyGroupsActivity.class);
                intent.putExtra("option", "CreateGroup");
                startActivity(intent);
            }
        });


    }


    public void resetCreateNewForm() {
        groupNameTextInputEditText.setText("");
        categoryAutoCompleteTextView.setText("");
        addGroupTelegramLinkNameTextInputEditText.setText("");
        addGroupWhatsappLinkNameTextInputEditText.setText("");
        addGroupChooseTagsAutoComplete.setText("");
        choosedTags = new ArrayList<>();
        choosedTagsChipGroup.removeAllViews();


    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void validateNewGroupCreation() {
        boolean isValidForm = true;

        String groupName = "", categoryId, whatsAppGroupLink = "", telegramGroupLink = "";


        if (groupNameTextInputEditText.length() == 0) {
            groupNameTextInputEditText.setError(requireActivity().getString(R.string.required_field));
            isValidForm = false;

        } else {
            groupNameTextInputEditText.setError(null);

            groupName = groupNameTextInputEditText.getText().toString();
        }

        if (categoryAutoCompleteTextView.length() == 0) {
            categoryAutoCompleteTextView.setError(requireActivity().getString(R.string.required_field));
            isValidForm = false;
        } else {
            categoryAutoCompleteTextView.setError(null);

        }

        if (addGroupTelegramLinkNameTextInputEditText.length() == 0 && addGroupWhatsappLinkNameTextInputEditText.length() == 0) {
            addGroupTelegramLinkNameTextInputEditText.setError(requireActivity().getString(R.string.required_field_social));
            addGroupWhatsappLinkNameTextInputEditText.setError(requireActivity().getString(R.string.required_field_social));
            isValidForm = false;
        } else {
            addGroupTelegramLinkNameTextInputEditText.setError(null);
            addGroupWhatsappLinkNameTextInputEditText.setError(null);

            whatsAppGroupLink = addGroupWhatsappLinkNameTextInputEditText.getText().toString();
            telegramGroupLink = addGroupTelegramLinkNameTextInputEditText.getText().toString();
        }


        for (int i = 0; i < choosedTagsChipGroup.getChildCount(); i++) {
            Chip chip = (Chip) choosedTagsChipGroup.getChildAt(i);
            choosedTags.add(chip.getText().toString());
        }

        if (choosedTags.size() <= 1) {
            addGroupChooseTagsAutoComplete.setError(requireActivity().getString(R.string.required_field_choosed_tags));
            isValidForm = false;
        } else {
            addGroupChooseTagsAutoComplete.setError(null);

        }

        APIInterface apiInterface = APIClient.getApiClientWithCredential(requireContext()).create(APIInterface.class);


        List<ConnectionsResponseModel> connnectionList = new ArrayList<>();
        connnectionList.add(new ConnectionsResponseModel(whatsAppGroupLink, whatsAppGroupLink, 0, "WHATSAPP"));
        connnectionList.add(new ConnectionsResponseModel(telegramGroupLink, telegramGroupLink, 1, "TELEGRAM"));


        if (isValidForm) {
            addNewAccountLoadingSpinViewKit.setVisibility(View.VISIBLE);
            Call<CreateGroupResponseModel> call = apiInterface.addGroup(new CreateGroupRequestBody(
                    groupName,
                    "cat-0ecb31a2-592a-4f5b-a4f4-989cf04568ea",

                    "No announcements",
                    "string",
                    choosedTags,
                    connnectionList
            ));
            call.enqueue(new Callback<CreateGroupResponseModel>() {
                @RequiresApi(api = Build.VERSION_CODES.M)
                @Override
                public void onResponse(Call<CreateGroupResponseModel> call, Response<CreateGroupResponseModel> response) {

                    CreateGroupResponseModel body = response.body();
                    if ((!response.isSuccessful()) && response.body() != null && response.body().groupId != null) {
                        Toast.makeText(requireContext(), R.string.create_new_group_success_message, Toast.LENGTH_LONG).show();
                        postGroupCreateMessageTextView.setText(requireContext().getString(R.string.create_new_group_failed_message));
                        postGroupCreateMessageTextView.setVisibility(View.VISIBLE);
                        showMyGroupViewUI();
                    } else {
                        addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);
                        postGroupCreateMessageTextView.setText(requireContext().getString(R.string.create_new_group_failed_message));
                        postGroupCreateMessageTextView.setVisibility(View.VISIBLE);
                    }


                }

                @Override
                public void onFailure(Call<CreateGroupResponseModel> call, Throwable t) {
                    addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);
                    postGroupCreateMessageTextView.setText(requireContext().getString(R.string.create_new_group_failed_message));
                    postGroupCreateMessageTextView.setVisibility(View.VISIBLE);
                }
            });
        } else {
            postGroupCreateMessageTextView.setText(requireContext().getString(R.string.create_new_group_validation_failed_message));
            postGroupCreateMessageTextView.setVisibility(View.VISIBLE);

        }
    }


    private void showInitialViewUI() {
        myGroupViewContainer.setVisibility(View.VISIBLE);
        addGroupViewContainer.setVisibility(View.GONE);
    }

    private void showCreateGroupViewUI() {
        myGroupViewContainer.setVisibility(View.GONE);
        addGroupViewContainer.setVisibility(View.VISIBLE);
    }

    private void showMyGroupViewUI() {
        resetCreateNewForm();
        myGroupViewContainer.setVisibility(View.VISIBLE);
        addGroupViewContainer.setVisibility(View.GONE);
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

        createNewGroupBtn.setOnClickListener(v -> showCreateGroupViewUI());

        cancelGroupCreation.setOnClickListener(v -> showMyGroupViewUI());
    }

    private void processSignIn() {
        Intent intent = googleSignInClient.getSignInIntent();
        startActivityForResult(intent, 100);

    }

    @Override
    public void onResume() {
        super.onResume();
        GoogleSignInAccount googleSignInAccount = GoogleSignIn.getLastSignedInAccount(requireContext());
//        googleSignInAccount.getServerAuthCode();

//        googleSignInAccount.getIdToken().
//        GoogleAuthUtil.getToken()


        if (googleSignInAccount != null) {
            String welcomeWithUserName = requireActivity().getString(R.string.welcome) + " " + googleSignInAccount.getDisplayName();
            userNameWithWelcomeMessage.setText(welcomeWithUserName);


            if (googleSignInAccount.getPhotoUrl() != null) {
                Glide.with(requireContext())
                        .load(googleSignInAccount.getPhotoUrl().toString())
                        .circleCrop()
                        .into(userProfileImage);
            }

            if (googleSignInAccount.isExpired()) {
//                googleSignInAccount.getAccount().
//                GoogleSignInAccount _currentUser;
//                _currentUser.to
                Log.i("isExpired**", "TRUE");
            } else {
                Log.i("isExpired**", "FALSE");
            }

            if (googleSignInAccount.getIdToken() != null) {

                Log.i("Token**", googleSignInAccount.getIdToken());

            } else {
                Log.i("Mur", "it is null");
            }

            if (googleSignInAccount.getServerAuthCode() != null) {
                Log.i("Token*-", googleSignInAccount.getIdToken());

            } else {
                Log.i("Mur", "it is null");
            }

            myGroupsViewModel.myGroups();

        }


    }

    @Override
    public void onStart() {
        super.onStart();
        new LoadCategoryWebTask().execute();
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
        Log.i("Sivams", String.valueOf(resultCode));
        if (resultCode == Activity.RESULT_OK) {
            Log.i("Sivams", "yyyy");
            Uri uri = Objects.requireNonNull(data).getData();
            chooseGroupImageView.setImageURI(uri);

        } else if (resultCode == ImagePicker.RESULT_ERROR) {
            Toast.makeText(requireContext(), ImagePicker.getError(data), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "Task Cancelled", Toast.LENGTH_SHORT).show();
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


    public class LoadCategoryWebTask extends AsyncTask<Void, Void, String> {
        @Override
        protected String doInBackground(Void... voids) {


            APIInterface apiInterface = APIClient.getApiClient().create(APIInterface.class);
            Call<GetAllCategoriesResponse> call = apiInterface.getCategories();
            requireActivity().runOnUiThread(() -> {
                accountLoadingView.setVisibility(View.VISIBLE);
            });

            call.enqueue(new Callback<GetAllCategoriesResponse>() {

                @Override
                public void onResponse(Call<GetAllCategoriesResponse> call, Response<GetAllCategoriesResponse> response) {

                    if (response.body() != null) {


                        requireActivity().runOnUiThread(() -> {
                            List<CategoriesResponse> categoriesResponseList = response.body().categories;
                            ArrayList<String> categoriesArrayList = new ArrayList<>();
                            for (CategoriesResponse categoriesResponse :
                                    categoriesResponseList) {

                                categoriesArrayList.add(categoriesResponse.name);
                            }

                            ArrayAdapter<String> adapter = new ArrayAdapter<String>
                                    (requireContext(), android.R.layout.select_dialog_item, categoriesArrayList);
                            categoryAutoCompleteTextView.setAdapter(adapter);


                            accountLoadingView.setVisibility(View.GONE);
                        });
                    }

                }

                @Override
                public void onFailure(Call<GetAllCategoriesResponse> call, Throwable t) {
                    requireActivity().runOnUiThread(() -> {
                        accountLoadingView.setVisibility(View.GONE);
                    });
                }
            });


            return null;
        }
    }

}
