package edu.kean.fitnessapp.ui.plan;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.ChipGroup;

import java.util.Locale;

import edu.kean.fitnessapp.MainActivity;
import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.ProfilePreferences;
import edu.kean.fitnessapp.model.PlanSelection;

public class MyPlanFragment extends Fragment {
    private static final String STATE_AVATAR_FOCUS = "avatar_focus";
    private static final String STATE_AVATAR_ROTATION = "avatar_rotation";
    private static final String STATE_CALENDAR_DATE = "calendar_date";

    private AppPreferences preferences;
    private ProfilePreferences profile;
    private TextView planName;
    private TextView planSummary;
    private TextView selectedMusic;
    private WorkoutAvatarView avatar;
    private ChipGroup avatarFocus;
    private TextView editMeasurements;
    private MyPlanCalendarView calendar;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_my_plan, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        preferences = new AppPreferences(requireContext());
        profile = new ProfilePreferences(requireContext());
        planName = view.findViewById(R.id.my_plan_name);
        planSummary = view.findViewById(R.id.my_plan_summary);
        selectedMusic = view.findViewById(R.id.selected_music_text);
        avatar = view.findViewById(R.id.workout_avatar);
        avatarFocus = view.findViewById(R.id.workout_avatar_focus);
        editMeasurements = view.findViewById(R.id.workout_avatar_edit_measurements);
        calendar = view.findViewById(R.id.my_plan_calendar);

        avatar.setOnFocusSelectedListener(this::selectAvatarFocus);
        avatarFocus.setOnCheckedStateChangeListener((group, checkedIds) ->
                avatar.setSelectedFocus(getAvatarFocus()));
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(STATE_CALENDAR_DATE)) {
                calendar.restoreDate(savedInstanceState.getLong(STATE_CALENDAR_DATE));
            }
            avatarFocus.check(savedInstanceState.getInt(STATE_AVATAR_FOCUS, View.NO_ID));
            if (savedInstanceState.containsKey(STATE_AVATAR_ROTATION)) {
                avatar.setRotationDegrees(savedInstanceState.getFloat(STATE_AVATAR_ROTATION));
            }
        }

        editMeasurements.setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).selectNavigationItem(R.id.nav_profile);
            }
        });
        view.findViewById(R.id.build_plan_button).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PlanBuilderActivity.class);
            String focus = getAvatarFocus();
            if (focus != null) {
                intent.putExtra(PlanBuilderActivity.EXTRA_INITIAL_FOCUS, focus);
            }
            startActivity(intent);
        });
        view.findViewById(R.id.trainer_plans_button).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TrainerPlansActivity.class)));
        view.findViewById(R.id.music_button).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), MusicActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (preferences != null) {
            refresh();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (getView() != null) {
            outState.putInt(STATE_AVATAR_FOCUS, avatarFocus.getCheckedChipId());
            outState.putFloat(STATE_AVATAR_ROTATION, avatar.getRotationDegrees());
            outState.putLong(STATE_CALENDAR_DATE, calendar.selectedDateMillis());
        }
    }

    private void selectAvatarFocus(String focus) {
        if (PlanSelection.FOCUS_UPPER_BODY.equals(focus)) {
            avatarFocus.check(R.id.workout_avatar_upper);
        } else if (PlanSelection.FOCUS_CORE.equals(focus)) {
            avatarFocus.check(R.id.workout_avatar_core);
        } else if (PlanSelection.FOCUS_LOWER_BODY.equals(focus)) {
            avatarFocus.check(R.id.workout_avatar_lower);
        }
    }

    @Nullable
    private String getAvatarFocus() {
        int selected = avatarFocus.getCheckedChipId();
        if (selected == R.id.workout_avatar_upper) return PlanSelection.FOCUS_UPPER_BODY;
        if (selected == R.id.workout_avatar_core) return PlanSelection.FOCUS_CORE;
        if (selected == R.id.workout_avatar_lower) return PlanSelection.FOCUS_LOWER_BODY;
        return null;
    }

    private void refresh() {
        String height = profile.getHeightCm();
        String weight = profile.getWeightKg();
        avatar.setMeasurements(height, weight);
        editMeasurements.setText(height.isEmpty() || weight.isEmpty()
                ? R.string.workout_avatar_add_measurements
                : R.string.workout_avatar_edit_measurements);

        if (preferences.hasActivePlan()) {
            planName.setText(preferences.getActivePlanName());
            String summary = getString(
                    R.string.plan_summary_format,
                    preferences.getDaysPerWeek(),
                    preferences.getSessionMinutes(),
                    displayIntensity(preferences.getIntensity())
            );
            if (AppPreferences.SOURCE_TRAINER.equals(preferences.getPlanSource())
                    && !preferences.getTrainerName().isEmpty()) {
                summary = getString(R.string.trainer_summary_format, preferences.getTrainerName(), summary);
            }
            planSummary.setText(summary);
        } else if (preferences.hasScheduledTrainerVideos()) {
            planName.setText(R.string.my_plan_calendar_videos_only_title);
            planSummary.setText(R.string.my_plan_calendar_videos_only_summary);
        } else {
            planName.setText(R.string.no_active_plan);
            planSummary.setText(R.string.no_active_plan_detail);
        }
        calendar.refresh();

        String musicTitle = preferences.getSelectedMusicTitle();
        if (musicTitle.isEmpty()) {
            selectedMusic.setVisibility(View.GONE);
        } else {
            selectedMusic.setText(getString(R.string.selected_music_format, musicTitle));
            selectedMusic.setVisibility(View.VISIBLE);
        }
    }

    private String displayIntensity(String value) {
        String lower = value == null ? "" : value.toLowerCase(Locale.US);
        if (lower.isEmpty()) return "Moderate";
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
