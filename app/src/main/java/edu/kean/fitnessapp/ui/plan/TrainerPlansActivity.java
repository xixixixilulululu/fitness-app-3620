package edu.kean.fitnessapp.ui.plan;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.TrainerRepository;
import edu.kean.fitnessapp.data.TrainerVideoRepository;
import edu.kean.fitnessapp.model.TrainerPlan;
import edu.kean.fitnessapp.model.TrainerVideo;

public class TrainerPlansActivity extends AppCompatActivity {
    private List<TrainerPlan> trainerPlans;
    private AppPreferences preferences;
    private LinearLayout videoItems;
    private TextInputEditText videoLink;
    private TextInputLayout videoLinkField;
    @Nullable private DatePickerDialog videoDatePicker;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trainer_plans);

        preferences = new AppPreferences(this);
        videoItems = findViewById(R.id.trainer_video_items);
        videoLink = findViewById(R.id.trainer_video_link);
        videoLinkField = findViewById(R.id.trainer_video_link_field);
        findViewById(R.id.trainer_video_import_button).setOnClickListener(v -> importVideo(false));
        findViewById(R.id.trainer_video_import_date_button).setOnClickListener(v -> importVideo(true));
        videoLink.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            importVideo(true);
            return true;
        });

        trainerPlans = TrainerRepository.getPlans();
        bindProfileMetrics(R.id.maya_profile_metrics, trainerPlans.get(0));
        bindProfileMetrics(R.id.jordan_profile_metrics, trainerPlans.get(1));
        bindProfileMetrics(R.id.alex_profile_metrics, trainerPlans.get(2));
        findViewById(R.id.trainer_back_button).setOnClickListener(v -> finish());
        findViewById(R.id.follow_maya_button).setOnClickListener(v -> savePlan(trainerPlans.get(0)));
        findViewById(R.id.follow_jordan_button).setOnClickListener(v -> savePlan(trainerPlans.get(1)));
        findViewById(R.id.follow_alex_button).setOnClickListener(v -> savePlan(trainerPlans.get(2)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderVideos();
    }

    @Override
    protected void onDestroy() {
        if (videoDatePicker != null) videoDatePicker.dismiss();
        super.onDestroy();
    }

    private void renderVideos() {
        Set<String> addedIds = new HashSet<>();
        for (TrainerVideo video : preferences.getTrainerVideosForDate(Calendar.getInstance())) {
            addedIds.add(video.getId());
        }
        List<TrainerVideo> videos = new ArrayList<>(TrainerVideoRepository.getVideos());
        videos.addAll(preferences.getImportedTrainerVideos());
        videoItems.removeAllViews();
        for (TrainerVideo video : videos) {
            View row = getLayoutInflater().inflate(R.layout.trainer_video_item, videoItems, false);
            TextView title = row.findViewById(R.id.trainer_video_item_title);
            TextView details = row.findViewById(R.id.trainer_video_item_details);
            title.setText(video.getTitle());
            String creator = video.getCreator().isEmpty()
                    ? getString(R.string.trainer_video_source) : video.getCreator();
            details.setText(video.getMinutes() == 0 ? creator
                    : getString(R.string.trainer_video_creator_duration, creator, video.getMinutes()));
            TrainerVideoMedia.loadCover((ImageView) row.findViewById(R.id.trainer_video_cover), video);
            MaterialButton watch = row.findViewById(R.id.trainer_video_watch_button);
            watch.setContentDescription(getString(R.string.trainer_video_watch_description, video.getTitle()));
            watch.setOnClickListener(v -> TrainerVideoMedia.open(this, video));
            MaterialButton add = row.findViewById(R.id.trainer_video_add_button);
            bindAddButton(add, video, addedIds.contains(video.getId()));
            add.setOnClickListener(v -> {
                showAddResult(preferences.addTrainerVideoForToday(video.getId()));
                renderVideos();
            });
            View addDate = row.findViewById(R.id.trainer_video_add_date_button);
            addDate.setContentDescription(getString(R.string.trainer_video_add_date_description,
                    video.getTitle()));
            addDate.setOnClickListener(v -> chooseVideoDate(video, false));
            videoItems.addView(row);
        }
    }

    private void bindAddButton(MaterialButton button, TrainerVideo video, boolean added) {
        button.setEnabled(!added);
        button.setText(added ? R.string.trainer_video_added : R.string.trainer_video_add);
        button.setContentDescription(getString(added ? R.string.trainer_video_added_description
                : R.string.trainer_video_add_description, video.getTitle()));
    }

    private void importVideo(boolean chooseDate) {
        String link = videoLink.getText() == null ? "" : videoLink.getText().toString();
        TrainerVideo video = TrainerVideoRepository.parseYouTubeLink(link);
        if (video == null) {
            videoLinkField.setError(getString(R.string.trainer_video_invalid_link));
            videoLink.requestFocus();
            return;
        }
        videoLinkField.setError(null);
        InputMethodManager input = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (input != null) input.hideSoftInputFromWindow(videoLink.getWindowToken(), 0);
        videoLink.clearFocus();
        if (chooseDate) {
            chooseVideoDate(video, true);
        } else {
            showAddResult(preferences.importTrainerVideoForToday(video));
            finishImport(video);
        }
    }

    private void chooseVideoDate(TrainerVideo video, boolean importing) {
        if (videoDatePicker != null) videoDatePicker.dismiss();
        videoDatePicker = MyPlanDatePicker.show(this, System.currentTimeMillis(),
                R.string.trainer_video_date_title, millis -> {
                    Calendar date = Calendar.getInstance();
                    date.setTimeInMillis(millis);
                    boolean added = importing
                            ? preferences.importTrainerVideoForDate(date, video)
                            : preferences.addTrainerVideoForDate(date, video.getId());
                    String label = DateFormat.getDateInstance(DateFormat.MEDIUM).format(date.getTime());
                    Toast.makeText(this, getString(added ? R.string.trainer_video_added_on_date
                            : R.string.trainer_video_already_on_date, label), Toast.LENGTH_SHORT).show();
                    if (importing) {
                        finishImport(video);
                    } else if (added) {
                        renderVideos();
                    }
                });
        videoDatePicker.setOnDismissListener(dialog -> {
            if (videoDatePicker == dialog) videoDatePicker = null;
        });
    }

    private void finishImport(TrainerVideo video) {
        videoLink.setText("");
        renderVideos();
        if (TrainerVideoRepository.findById(video.getId()) == null) {
            TrainerVideoMedia.loadMetadata(video, enriched -> {
                preferences.updateImportedTrainerVideo(enriched);
                if (!isDestroyed() && !isFinishing()) renderVideos();
            });
        }
    }

    private void showAddResult(boolean added) {
        Toast.makeText(this, added ? R.string.trainer_video_added_message
                : R.string.trainer_video_duplicate_message, Toast.LENGTH_SHORT).show();
    }

    private void bindProfileMetrics(int textViewId, TrainerPlan plan) {
        int totalInches = (int) Math.round(plan.getHeightCm() / 2.54);
        int feet = totalInches / 12;
        int inches = totalInches % 12;
        int startingWeightLb = (int) Math.round(plan.getStartingWeightKg() * 2.2046226218);
        int currentWeightLb = (int) Math.round(plan.getCurrentWeightKg() * 2.2046226218);

        TextView metrics = findViewById(textViewId);
        metrics.setText(getString(
                R.string.trainer_profile_metrics_format,
                plan.getHeightCm(),
                feet,
                inches,
                plan.getStartingWeightKg(),
                startingWeightLb,
                plan.getCurrentWeightKg(),
                currentWeightLb,
                plan.getExampleJourneyDays()
        ));
    }

    private void savePlan(TrainerPlan plan) {
        new AppPreferences(this).saveTrainerPlan(plan);
        Toast.makeText(this, R.string.trainer_plan_saved, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(MainActivity.EXTRA_DESTINATION, MainActivity.DESTINATION_HOME);
        startActivity(intent);
        finish();
    }
}
