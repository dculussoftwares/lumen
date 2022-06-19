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
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProviders;

import com.github.dhaval2404.imagepicker.ImagePicker;
import com.github.ybq.android.spinkit.style.Wave;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.adapters.TagsAutoCompleteAdapter;
import com.softwares.bannari.whatstouch.api.APIClient;
import com.softwares.bannari.whatstouch.api.APIInterface;
import com.softwares.bannari.whatstouch.api.ConnectionsResponseModel;
import com.softwares.bannari.whatstouch.groups.models.CategoriesResponse;
import com.softwares.bannari.whatstouch.groups.models.CreateGroupRequestBody;
import com.softwares.bannari.whatstouch.groups.models.CreateGroupResponseModel;
import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.viewmodels.TagsSearchViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreateNewGroupsFragment extends Fragment {
    private Button createNewGroupBtn, cancelGroupCreation, chooseGroupImageBtn, addTagsFromAutoCompleteBtn, saveNewGroupBtn, myGroupBtn, creatNewGroupBtn;
    ImageView googleSignInImage, userProfileImage, chooseGroupImageView;
    private TextInputEditText groupNameTextInputEditText, addGroupWhatsappLinkNameTextInputEditText, addGroupTelegramLinkNameTextInputEditText;
    private AutoCompleteTextView categoryAutoCompleteTextView, addGroupChooseTagsAutoComplete;
    private ChipGroup choosedTagsChipGroup;
    TextView userNameWithWelcomeMessage, postGroupCreateMessageTextView;
    ArrayList<String> choosedTags = new ArrayList<>();
    private ProgressBar accountLoadingView, addNewAccountLoadingSpinViewKit;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_create_new_groups, container, false);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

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
        postGroupCreateMessageTextView = view.findViewById(R.id.post_group_create_message);
        postGroupCreateMessageTextView.setVisibility(View.GONE);


        accountLoadingView = view.findViewById(R.id.account_loading_spin_view_kit);
        addNewAccountLoadingSpinViewKit = view.findViewById(R.id.add_new_account_loading_spin_view_kit);
        accountLoadingView.setIndeterminateDrawable(new Wave());
        addNewAccountLoadingSpinViewKit.setIndeterminateDrawable(new Wave());
        accountLoadingView.setVisibility(View.GONE);
        addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);


        chooseGroupImageBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ImagePicker.with(CreateNewGroupsFragment.this)

                        .crop(3f, 2f)
                        .compress(1024)
                        .maxResultSize(1080, 1080)
                        .start();
            }
        });

        ArrayList<String> choosedTagsArrayList = new ArrayList<>();
        for (String tag : choosedTagsArrayList) {
            Chip c = new Chip(requireContext());
            c.setText(tag);
            choosedTagsChipGroup.addView(c);
        }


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
                if (!choosedTagsArrayList.contains(selectedTag)) {
                    choosedTagsArrayList.add(selectedTag);
                    Chip c = new Chip(requireContext());
                    c.setText(selectedTag);
                    choosedTagsChipGroup.addView(c);
                }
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
                    if (response.isSuccessful() && response.body() != null && response.body().groupId != null) {
                        Toast.makeText(requireContext(), R.string.create_new_group_success_message, Toast.LENGTH_LONG).show();
                        postGroupCreateMessageTextView.setText(requireContext().getString(R.string.create_new_group_success_message));
                        postGroupCreateMessageTextView.setVisibility(View.VISIBLE);
                        addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);
                        resetCreateNewForm();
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


    public void resetCreateNewForm() {
        groupNameTextInputEditText.setText("");
        categoryAutoCompleteTextView.setText("");
        addGroupTelegramLinkNameTextInputEditText.setText("");
        addGroupWhatsappLinkNameTextInputEditText.setText("");
        addGroupChooseTagsAutoComplete.setText("");
        choosedTags = new ArrayList<>();
        choosedTagsChipGroup.removeAllViews();


    }

    @Override
    public void onStart() {
        super.onStart();
        new LoadCategoryWebTask().execute();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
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
