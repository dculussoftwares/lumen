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

import com.bumptech.glide.Glide;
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
import com.softwares.bannari.whatstouch.api.GroupDetailResponseModel;
import com.softwares.bannari.whatstouch.groups.models.AddGroupPhotoResponseModel;
import com.softwares.bannari.whatstouch.groups.models.CategoriesResponse;
import com.softwares.bannari.whatstouch.groups.models.CreateGroupRequestBody;
import com.softwares.bannari.whatstouch.groups.models.CreateGroupResponseModel;
import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.viewmodels.TagsSearchViewModel;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreateNewGroupsFragment extends Fragment {
    private Button cancelGroupCreation, chooseGroupImageBtn, addTagsFromAutoCompleteBtn, saveNewGroupBtn;
    ImageView chooseGroupImageView;
    private TextInputEditText groupNameTextInputEditText, addGroupWhatsappLinkNameTextInputEditText, addGroupTelegramLinkNameTextInputEditText;
    private AutoCompleteTextView categoryAutoCompleteTextView, addGroupChooseTagsAutoComplete;
    private ChipGroup choosedTagsChipGroup;
    TextView postGroupCreateMessageTextView;
    ArrayList<String> choosedTags = new ArrayList<>();
    private ProgressBar categoryLoadingView, groupDetailLoadingView, addNewAccountLoadingSpinViewKit;
    HashMap<String, String> categoriesKeyValues = new HashMap<>();
    APIInterface apiInterface;
    File file;
    Uri fileUri;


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
        postGroupCreateMessageTextView = view.findViewById(R.id.post_group_create_message);
        postGroupCreateMessageTextView.setVisibility(View.GONE);


        categoryLoadingView = view.findViewById(R.id.category_loading_view);
        groupDetailLoadingView = view.findViewById(R.id.group_detail_loading);
        addNewAccountLoadingSpinViewKit = view.findViewById(R.id.add_new_account_loading_spin_view_kit);
        categoryLoadingView.setIndeterminateDrawable(new Wave());
        groupDetailLoadingView.setIndeterminateDrawable(new Wave());
        addNewAccountLoadingSpinViewKit.setIndeterminateDrawable(new Wave());
        categoryLoadingView.setVisibility(View.GONE);
        groupDetailLoadingView.setVisibility(View.GONE);
        addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);


        chooseGroupImageBtn.setOnClickListener(v -> ImagePicker.with(CreateNewGroupsFragment.this)
                .crop(3f, 2f)
                .compress(1024)
                .maxResultSize(1080, 1080)
                .start());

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

        addGroupChooseTagsAutoComplete.setOnItemClickListener((parent, view1, position, id) -> {
            String selectedTag = (String) addGroupChooseTagsAutoComplete.getAdapter().getItem(position);
            if (!choosedTagsArrayList.contains(selectedTag)) {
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

        cancelGroupCreation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetCreateNewForm();
            }
        });

        apiInterface = APIClient.getApiClientWithCredential(requireContext()).create(APIInterface.class);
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


        List<ConnectionsResponseModel> connnectionList = new ArrayList<>();
        connnectionList.add(new ConnectionsResponseModel(whatsAppGroupLink, whatsAppGroupLink, 0, "WHATSAPP"));
        connnectionList.add(new ConnectionsResponseModel(telegramGroupLink, telegramGroupLink, 1, "TELEGRAM"));


        if (isValidForm) {
            addNewAccountLoadingSpinViewKit.setVisibility(View.VISIBLE);

            categoryId = categoriesKeyValues.get(categoryAutoCompleteTextView.getText().toString());

            String fileName = InputStreamRequestBody.Companion.getFileName(requireContext(), fileUri);

            InputStreamRequestBody inputStreamRequestBody = new InputStreamRequestBody(requireContext(), fileUri);
            MultipartBody.Part multipartBody = MultipartBody.Part.createFormData("file", fileName, inputStreamRequestBody);

            Call<AddGroupPhotoResponseModel> addGroupPhotoCall = apiInterface.addGroupPhoto("GroupsImage", multipartBody);
            String finalGroupName = groupName;
            addGroupPhotoCall.enqueue(new Callback<AddGroupPhotoResponseModel>() {
                @Override
                public void onResponse(Call<AddGroupPhotoResponseModel> call, Response<AddGroupPhotoResponseModel> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().assetKey != null) {
                        String imageAssetKey = response.body().assetKey;
                        Call<CreateGroupResponseModel> addGroupCall = apiInterface.addGroup(new CreateGroupRequestBody(
                                finalGroupName,
                                categoryId,
                                "No announcements",
                                imageAssetKey,
                                choosedTags,
                                connnectionList
                        ));
                        addGroupCall.enqueue(new Callback<CreateGroupResponseModel>() {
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
                        addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);
                        postGroupCreateMessageTextView.setText(requireContext().getString(R.string.create_new_group_failed_upload_group_photo_message));
                        postGroupCreateMessageTextView.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onFailure(Call<AddGroupPhotoResponseModel> call, Throwable t) {

                    addNewAccountLoadingSpinViewKit.setVisibility(View.GONE);
                    postGroupCreateMessageTextView.setText(requireContext().getString(R.string.create_new_group_failed_upload_group_photo_message));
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
        Bundle bundle = this.getArguments();
        if (bundle != null) {
            String groupId = bundle.getString(Constants.GROUP_ID_KEY, null);
            new LoadGroupDetailWebTask(groupId).execute();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == Activity.RESULT_OK) {
            Log.i("Sivams", "yyyy");
            Uri uri = Objects.requireNonNull(data).getData();
            chooseGroupImageView.setImageURI(uri);

            file = new File(uri.toString());
            fileUri = uri;
            int x = 0;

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
                categoryLoadingView.setVisibility(View.VISIBLE);
            });

            call.enqueue(new Callback<GetAllCategoriesResponse>() {

                @Override
                public void onResponse(Call<GetAllCategoriesResponse> call, Response<GetAllCategoriesResponse> response) {

                    if (response.body() != null) {


                        requireActivity().runOnUiThread(() -> {
                            List<CategoriesResponse> categoriesResponseList = response.body().categories;
                            for (CategoriesResponse categoriesResponse :
                                    categoriesResponseList) {


                                categoriesKeyValues.put(categoriesResponse.name, categoriesResponse.id);
                            }
                            Set<String> categoriesList = categoriesKeyValues.keySet();
                            ArrayList<String> categoriesArrayList = new ArrayList<>(categoriesList);

                            ArrayAdapter<String> adapter = new ArrayAdapter<String>
                                    (requireContext(), android.R.layout.select_dialog_item, categoriesArrayList);
                            categoryAutoCompleteTextView.setAdapter(adapter);


                            categoryLoadingView.setVisibility(View.GONE);
                        });
                    }

                }

                @Override
                public void onFailure(Call<GetAllCategoriesResponse> call, Throwable t) {
                    requireActivity().runOnUiThread(() -> {
                        categoryLoadingView.setVisibility(View.GONE);
                    });
                }
            });


            return null;
        }
    }

    public class LoadGroupDetailWebTask extends AsyncTask<Void, Void, String> {

        final String groupId;

        public LoadGroupDetailWebTask(String groupId) {
            this.groupId = groupId;
        }

        @Override
        protected String doInBackground(Void... voids) {
            APIInterface apiInterface;
            apiInterface = APIClient.getApiClient().create(APIInterface.class);
            Call<GroupDetailResponseModel> call = apiInterface.getGroupDetail(groupId);

            requireActivity().runOnUiThread(() -> {
                groupDetailLoadingView.setVisibility(View.VISIBLE);
            });

            call.enqueue(new Callback<GroupDetailResponseModel>() {
                @Override
                public void onResponse(Call<GroupDetailResponseModel> call, Response<GroupDetailResponseModel> response) {

                    if (response.body() != null) {
                        GroupDetailResponseModel groupDetailResponseModel = response.body();
                        requireActivity().runOnUiThread(() -> {
                            groupNameTextInputEditText.setText(groupDetailResponseModel.groupName);
                            categoryAutoCompleteTextView.setText(groupDetailResponseModel.category);
                            for (ConnectionsResponseModel con :
                                    groupDetailResponseModel.connections) {
                                if (con.connectionType.equals(Constants.WHATSAPP_CONNECTION_TYPE)) {
                                    addGroupWhatsappLinkNameTextInputEditText.setText(con.link);
                                }

                                if (con.connectionType.equals(Constants.TELEGRAM_CONNECTION_TYPE)) {
                                    addGroupTelegramLinkNameTextInputEditText.setText(con.link);
                                }

                            }

                            for (String tag : groupDetailResponseModel.tags) {
                                Chip c = new Chip(requireContext());
                                c.setText(tag);
                                choosedTagsChipGroup.addView(c);
                            }

                            Glide.with(requireContext())
                                    .load(groupDetailResponseModel.imageKey)
                                    .into(chooseGroupImageView);

                        });
                        groupDetailLoadingView.setVisibility(View.GONE);

                    } else {
                        groupDetailLoadingView.setVisibility(View.GONE);
                    }

                }

                @Override
                public void onFailure(Call<GroupDetailResponseModel> call, Throwable t) {
                    groupDetailLoadingView.setVisibility(View.GONE);
                }
            });

            return null;
        }
    }

}
