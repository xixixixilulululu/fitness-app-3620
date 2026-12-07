package edu.kean.fitnessapp.ui.profile;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.data.AppPreferences;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.ProfilePreferences;

/** Profile details and optional local progress photos; no login or server required. */
public class ProfileFragment extends Fragment {
    private ProfilePreferences preferences;
    private TextInputEditText nameInput;
    private TextInputEditText weightInput;
    private TextInputEditText heightInput;
    private TextInputEditText chestInput;
    private TextInputEditText thighInput;
    private TextInputLayout chestContainer;
    private TextInputLayout thighContainer;
    private ChipGroup genderInput;
    private MaterialAutoCompleteTextView goalInput;
    private TextInputEditText targetWeightInput;
    private TextInputLayout targetWeightContainer;
    private MaterialAutoCompleteTextView lifestyleInput;
    private ImageView beforeImage;
    private ImageView afterImage;
    private TextView weightHistoryText;
    private TextView weightChangeText;
    private TextView activePlanText;
    private View removeBeforeButton;
    private View removeAfterButton;

    private final ActivityResultLauncher<String[]> pickBeforePhoto =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                    uri -> { if (uri != null) savePhoto(uri, true); });

    private final ActivityResultLauncher<String[]> pickAfterPhoto =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                    uri -> { if (uri != null) savePhoto(uri, false); });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        preferences = new ProfilePreferences(requireContext());
        nameInput = view.findViewById(R.id.profile_name);
        weightInput = view.findViewById(R.id.profile_weight);
        heightInput = view.findViewById(R.id.profile_height);
        chestInput = view.findViewById(R.id.profile_chest);
        thighInput = view.findViewById(R.id.profile_thigh);
        chestContainer = view.findViewById(R.id.profile_chest_container);
        thighContainer = view.findViewById(R.id.profile_thigh_container);
        genderInput = view.findViewById(R.id.profile_gender);
        // Reload the persisted selection instead of restoring a potentially stale view state.
        genderInput.setSaveFromParentEnabled(false);
        refreshGenderSelection();
        genderInput.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int selected = group.getCheckedChipId();
            if (selected != View.NO_ID) {
                preferences.setFemaleAvatar(selected == R.id.profile_gender_female);
            }
        });
        goalInput = view.findViewById(R.id.profile_goal);
        targetWeightInput = view.findViewById(R.id.profile_target_weight);
        targetWeightContainer = view.findViewById(R.id.profile_target_weight_container);
        lifestyleInput = view.findViewById(R.id.profile_lifestyle);
        beforeImage = view.findViewById(R.id.profile_before_image);
        afterImage = view.findViewById(R.id.profile_after_image);
        weightHistoryText = view.findViewById(R.id.profile_weight_history);
        weightChangeText = view.findViewById(R.id.profile_weight_change);
        activePlanText = view.findViewById(R.id.profile_active_plan_name);
        removeBeforeButton = view.findViewById(R.id.profile_remove_before);
        removeAfterButton = view.findViewById(R.id.profile_remove_after);

        nameInput.setText(preferences.getName());
        weightInput.setText(preferences.getWeightLbs());
        heightInput.setText(preferences.getHeightInches());
        chestInput.setText(preferences.getChestInches());
        thighInput.setText(preferences.getThighInches());
        targetWeightInput.setText(preferences.getTargetWeightLbs());
        String[] goalOptions = getResources().getStringArray(R.array.profile_goal_options);
        goalInput.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, goalOptions));
        // Older versions allowed freeform goals, including numbers such as "135".
        // Do not let that legacy value masquerade as a valid dropdown selection.
        String savedGoal = preferences.getGoal();
        boolean validSavedGoal = false;
        for (String option : goalOptions) {
            if (option.equals(savedGoal)) {
                validSavedGoal = true;
                break;
            }
        }
        goalInput.setText(validSavedGoal ? savedGoal : "", false);
        goalInput.setOnClickListener(v -> goalInput.showDropDown());
        goalInput.setOnItemClickListener((parent, item, position, id) ->
                updateTargetWeightVisibility());
        updateTargetWeightVisibility();
        String[] lifestyleOptions = getResources().getStringArray(R.array.profile_lifestyle_options);
        ArrayAdapter<String> lifestyleAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_list_item_1, lifestyleOptions);
        lifestyleInput.setAdapter(lifestyleAdapter);
        // Keep a previously saved value, including a custom value from the older text box.

        String savedLifestyle = preferences.getLifestyle();

        if (savedLifestyle == null) {
            savedLifestyle = "";
        }

// Match the saved value to the dropdown options.
        for (String option : lifestyleOptions) {
            if (option.equalsIgnoreCase(savedLifestyle.trim())) {
                savedLifestyle = option;
                break;
            }
        }

        lifestyleInput.setText(savedLifestyle, false);

        lifestyleInput.setOnClickListener(v -> lifestyleInput.showDropDown());

        view.findViewById(R.id.profile_save_button).setOnClickListener(v -> saveDetails(true));
        view.findViewById(R.id.profile_log_weight_button).setOnClickListener(v -> logWeight());
        view.findViewById(R.id.profile_open_plan_button).setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectNavigationItem(R.id.nav_my_plan);
            }
        });
        view.findViewById(R.id.profile_choose_before).setOnClickListener(v ->
                pickBeforePhoto.launch(new String[]{"image/*"}));
        view.findViewById(R.id.profile_choose_after).setOnClickListener(v ->
                pickAfterPhoto.launch(new String[]{"image/*"}));

        removeBeforeButton.setOnClickListener(v -> removePhoto(true));
        removeAfterButton.setOnClickListener(v -> removePhoto(false));
        refreshPhotoPreviews();
        refreshProgress();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (preferences != null) {
            refreshGenderSelection();
            refreshProgress();
            refreshPhotoPreviews();
        }
    }

    private void refreshGenderSelection() {
        genderInput.check(preferences.isFemaleAvatar()
                ? R.id.profile_gender_female : R.id.profile_gender_male);
    }

    private String textOf(android.widget.TextView field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private boolean isWeightGoal(String goal) {
        return goal.equals(getString(R.string.profile_goal_lose_weight))
                || goal.equals(getString(R.string.profile_goal_gain_weight))
                || goal.equals(getString(R.string.profile_goal_maintain_weight));
    }

    private void updateTargetWeightVisibility() {
        targetWeightContainer.setVisibility(isWeightGoal(textOf(goalInput))
                ? View.VISIBLE : View.GONE);
    }

    private static boolean isOptionalNumberInRange(String input, double min, double max) {
        if (input.isEmpty()) return true;
        try {
            double value = Double.parseDouble(input);
            return value >= min && value <= max;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private boolean validNumber(String input, TextInputEditText field,
                                double min, double max, int errorMessage) {
        if (isOptionalNumberInRange(input, min, max)) return true;
        field.setError(getString(errorMessage));
        return false;
    }

    private boolean validCircumference(String input, TextInputLayout container,
                                       double min, double max, int errorMessage) {
        boolean valid = isOptionalNumberInRange(input, min, max);
        container.setError(valid ? null : getString(errorMessage));
        return valid;
    }

    private boolean saveDetails(boolean showToast) {
        String name = textOf(nameInput);
        String weightLbs = textOf(weightInput);
        String heightInches = textOf(heightInput);
        String chestInches = textOf(chestInput);
        String thighInches = textOf(thighInput);
        String goal = textOf(goalInput);
        String lifestyle = textOf(lifestyleInput);
        String targetLbs = isWeightGoal(goal) ? textOf(targetWeightInput) : "";

        if (heightInches.isEmpty()) {
            heightInput.setError(getString(R.string.profile_height_required));
            heightInput.requestFocus();
            return false;
        }

        boolean validGoal = false;
        for (String option : getResources().getStringArray(R.array.profile_goal_options)) {
            if (option.equals(goal)) {
                validGoal = true;
                break;
            }
        }
        if (!validGoal) {
            goalInput.setError(getString(R.string.profile_goal_select_error));
            goalInput.requestFocus();
            return false;
        }

        if (!validNumber(weightLbs, weightInput, 1, 1500, R.string.profile_weight_error)
                || !validNumber(heightInches, heightInput, 20, 100, R.string.profile_height_error)
                || !validNumber(targetLbs, targetWeightInput, 1, 1500,
                        R.string.profile_target_weight_error)) {
            return false;
        }
        if (!validCircumference(chestInches, chestContainer, 15, 120, R.string.profile_chest_error)) {
            chestInput.requestFocus();
            return false;
        }
        if (!validCircumference(thighInches, thighContainer, 8, 80, R.string.profile_thigh_error)) {
            thighInput.requestFocus();
            return false;
        }

        preferences.saveDetailsImperial(name, weightLbs, heightInches,
                goal, lifestyle, targetLbs, chestInches, thighInches);
        if (showToast) {
            Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private void logWeight() {
        String value = textOf(weightInput);
        if (value.isEmpty()) {
            weightInput.setError(getString(R.string.profile_weight_required));
            return;
        }
        if (!saveDetails(false)) return;
        preferences.logWeightLbs(Double.parseDouble(value));
        refreshProgress();
        Toast.makeText(requireContext(), R.string.profile_weight_logged, Toast.LENGTH_SHORT).show();
    }

    private void refreshProgress() {
        List<ProfilePreferences.WeightEntry> history = preferences.getWeightHistory();
        if (history.isEmpty()) {
            weightHistoryText.setText(R.string.profile_weight_empty);
            weightChangeText.setText(R.string.profile_weight_no_change);
        } else {
            SimpleDateFormat format = new SimpleDateFormat("MMM d, yyyy  h:mm a", Locale.getDefault());
            StringBuilder lines = new StringBuilder();
            int firstShown = Math.max(0, history.size() - 5);
            for (int i = history.size() - 1; i >= firstShown; i--) {
                ProfilePreferences.WeightEntry entry = history.get(i);
                lines.append(format.format(new Date(entry.timestamp)))
                        .append("  —  ")
                        .append(String.format(Locale.getDefault(), "%.1f lbs",
                                ProfilePreferences.kilogramsToPounds(entry.kilograms)));
                if (i > firstShown) lines.append("\n");
            }
            weightHistoryText.setText(lines.toString());
            double difference = history.get(history.size() - 1).kilograms
                    - history.get(0).kilograms;
            weightChangeText.setText(getString(R.string.profile_weight_change_format,
                    ProfilePreferences.kilogramsToPounds(difference)));
        }
        AppPreferences workout = new AppPreferences(requireContext());
        activePlanText.setText(workout.hasActivePlan()
                ? workout.getActivePlanName() : getString(R.string.no_active_plan));
    }

    private void refreshPhotoPreviews() {
        if (preferences == null || beforeImage == null || afterImage == null) return;
        String before = preferences.getBeforePhotoUri();
        String after = preferences.getAfterPhotoUri();
        showPhoto(before, beforeImage);
        showPhoto(after, afterImage);
        removeBeforeButton.setEnabled(before != null && !before.isEmpty());
        removeAfterButton.setEnabled(after != null && !after.isEmpty());
    }

    private void removePhoto(boolean before) {
        if (before) {
            preferences.clearBeforePhoto();
        } else {
            preferences.clearAfterPhoto();
        }
        refreshPhotoPreviews();
        Toast.makeText(requireContext(), R.string.profile_photo_removed, Toast.LENGTH_SHORT).show();
    }

    private void savePhoto(Uri uri, boolean before) {
        try {
            // ACTION_OPEN_DOCUMENT grants a persistable read permission to the chosen photo.
            requireContext().getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (before) {
                preferences.saveBeforePhotoUri(uri.toString());
                refreshPhotoPreviews();
            } else {
                preferences.saveAfterPhotoUri(uri.toString());
                refreshPhotoPreviews();
            }
        } catch (SecurityException e) {
            Toast.makeText(requireContext(), R.string.profile_photo_permission_error,
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showPhoto(String uriString, ImageView imageView) {
        imageView.setImageResource(R.drawable.ic_person_body);
        if (uriString == null || uriString.isEmpty()) return;
        Uri uri = Uri.parse(uriString);
        // Downsample large phone photos so the two thumbnails don't exhaust memory.
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream stream = requireContext().getContentResolver().openInputStream(uri)) {
                if (stream == null) return;
                BitmapFactory.decodeStream(stream, null, bounds);
            }
            int sample = 1;
            while (bounds.outWidth / sample > 600 || bounds.outHeight / sample > 600) {
                sample *= 2;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            try (InputStream stream = requireContext().getContentResolver().openInputStream(uri)) {
                if (stream == null) return;
                Bitmap bitmap = BitmapFactory.decodeStream(stream, null, options);
                if (bitmap != null) imageView.setImageBitmap(bitmap);
            }
        } catch (IOException | SecurityException | IllegalArgumentException e) {
            Toast.makeText(requireContext(), R.string.profile_photo_load_error,
                    Toast.LENGTH_SHORT).show();
        }
    }
}
