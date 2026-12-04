package edu.kean.fitnessapp.ui.rewards;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Calendar;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.RewardCheckInPreferences;

public class RewardsFragment extends Fragment {
    private static final int[] BADGE_DAYS = {1, 7, 30, 90, 180, 365};
    private static final int[] BADGE_NAMES = {
            R.string.rewards_checkin_badge_1, R.string.rewards_checkin_badge_7,
            R.string.rewards_checkin_badge_30, R.string.rewards_checkin_badge_90,
            R.string.rewards_checkin_badge_180, R.string.rewards_checkin_badge_365
    };

    private AppPreferences preferences;
    private RewardCheckInPreferences checkInPreferences;
    private TextView points;
    private TextView completed;
    private TextView streak;
    private TextView milestone;
    private TextView checkInButton;
    private TextView checkInStreak;
    private TextView checkInBadge;
    private TextView nextCheckInBadge;
    private TextView checkInQuote;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_rewards, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        preferences = new AppPreferences(requireContext());
        checkInPreferences = new RewardCheckInPreferences(requireContext());
        points = view.findViewById(R.id.reward_points_value);
        completed = view.findViewById(R.id.completed_workouts_value);
        streak = view.findViewById(R.id.streak_value);
        milestone = view.findViewById(R.id.milestone_text);
        checkInButton = view.findViewById(R.id.rewards_checkin_button);
        checkInStreak = view.findViewById(R.id.rewards_checkin_streak);
        checkInBadge = view.findViewById(R.id.rewards_checkin_badge);
        nextCheckInBadge = view.findViewById(R.id.rewards_checkin_next_badge);
        checkInQuote = view.findViewById(R.id.rewards_checkin_quote);
        checkInButton.setOnClickListener(v -> {
            checkInPreferences.checkInToday();
            renderCheckIn();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        renderCheckIn();
        if (preferences != null) {
            int completedCount = preferences.getCompletedWorkouts();
            points.setText(getString(R.string.points_format, preferences.getRewardPoints()));
            completed.setText(getString(R.string.count_format, completedCount));
            int streakDays = preferences.getStreakDays();
            streak.setText(getResources().getQuantityString(
                    R.plurals.days_format,
                    streakDays,
                    streakDays
            ));

            if (completedCount == 0) {
                milestone.setText(R.string.milestone_first);
            } else if (completedCount < 3) {
                milestone.setText(R.string.milestone_three);
            } else if (completedCount < 7) {
                milestone.setText(R.string.milestone_week);
            } else {
                milestone.setText(R.string.milestone_consistency);
            }
        }
    }

    private void renderCheckIn() {
        RewardCheckInPreferences.Status status = checkInPreferences.getStatus();
        boolean checkedIn = status.isCheckedInToday();
        checkInButton.setEnabled(!checkedIn);
        checkInButton.setText(checkedIn
                ? R.string.rewards_checkin_action_done : R.string.rewards_checkin_action);
        int activeDays = status.getActiveStreak();
        checkInStreak.setText(getResources().getQuantityString(
                R.plurals.rewards_checkin_streak_days, activeDays, activeDays));

        int nextBadge = 0;
        while (nextBadge < BADGE_DAYS.length && status.getLongestStreak() >= BADGE_DAYS[nextBadge]) {
            nextBadge++;
        }
        checkInBadge.setText(nextBadge == 0
                ? R.string.rewards_checkin_badge_none : BADGE_NAMES[nextBadge - 1]);
        if (nextBadge == BADGE_DAYS.length) {
            nextCheckInBadge.setText(R.string.rewards_checkin_all_badges);
        } else {
            int days = BADGE_DAYS[nextBadge];
            nextCheckInBadge.setText(getResources().getQuantityString(
                    R.plurals.rewards_checkin_next_badge_format, days, days,
                    getString(BADGE_NAMES[nextBadge])));
        }

        String[] quotes = getResources().getStringArray(R.array.rewards_checkin_quotes);
        int dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
        checkInQuote.setText(quotes[dayOfYear % quotes.length]);
    }
}
