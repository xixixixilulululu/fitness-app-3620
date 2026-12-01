package edu.kean.fitnessapp.ui.profile;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;

import java.io.IOException;
import java.io.InputStream;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.ProfilePreferences;

/** Profile details and optional local progress photos; no login or server required. */
public class ProfileFragment extends Fragment {
    private ProfilePreferences preferences;
    private TextInputEditText nameInput;
    private TextInputEditText weightInput;
    private TextInputEditText goalInput;
    private TextInputEditText lifestyleInput;
    private ImageView beforeImage;
    private ImageView afterImage;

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
        goalInput = view.findViewById(R.id.profile_goal);
        lifestyleInput = view.findViewById(R.id.profile_lifestyle);
        beforeImage = view.findViewById(R.id.profile_before_image);
        afterImage = view.findViewById(R.id.profile_after_image);

        nameInput.setText(preferences.getName());
        weightInput.setText(preferences.getWeightKg());
        goalInput.setText(preferences.getGoal());
        lifestyleInput.setText(preferences.getLifestyle());

        view.findViewById(R.id.profile_save_button).setOnClickListener(v -> saveDetails());
        view.findViewById(R.id.profile_choose_before).setOnClickListener(v ->
                pickBeforePhoto.launch(new String[]{"image/*"}));
        view.findViewById(R.id.profile_choose_after).setOnClickListener(v ->
                pickAfterPhoto.launch(new String[]{"image/*"}));

        showPhoto(preferences.getBeforePhotoUri(), beforeImage);
        showPhoto(preferences.getAfterPhotoUri(), afterImage);
    }

    private String textOf(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private void saveDetails() {
        String name = textOf(nameInput);
        String weightKg = textOf(weightInput);
        String goal = textOf(goalInput);
        String lifestyle = textOf(lifestyleInput);

        if (!weightKg.isEmpty()) {
            try {
                double weight = Double.parseDouble(weightKg);
                if (Double.isNaN(weight) || Double.isInfinite(weight) || weight <= 0) {
                    weightInput.setError(getString(R.string.profile_weight_error));
                    return;
                }
            } catch (NumberFormatException e) {
                weightInput.setError(getString(R.string.profile_weight_error));
                return;
            }
        }
        preferences.saveDetails(name, weightKg, goal, lifestyle);
        Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show();
    }

    private void savePhoto(Uri uri, boolean before) {
        try {
            // ACTION_OPEN_DOCUMENT grants a persistable read permission to the chosen photo.
            requireContext().getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (before) {
                preferences.saveBeforePhotoUri(uri.toString());
                showPhoto(uri.toString(), beforeImage);
            } else {
                preferences.saveAfterPhotoUri(uri.toString());
                showPhoto(uri.toString(), afterImage);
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
        } catch (IOException | SecurityException e) {
            Toast.makeText(requireContext(), R.string.profile_photo_load_error,
                    Toast.LENGTH_SHORT).show();
        }
    }
}
