package edu.kean.fitnessapp.ui.rewards;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Calendar;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.AppPreferences;
import edu.kean.fitnessapp.data.RewardCheckInPreferences;
import edu.kean.fitnessapp.data.RewardsCatalog;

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
    private TextView lifetimePoints;
    private TextView redeemedPoints;
    private LinearLayout offersContainer;
    private TextView redemptionHistory;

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
        lifetimePoints = view.findViewById(R.id.rewards_lifetime_points);
        redeemedPoints = view.findViewById(R.id.rewards_redeemed_points);
        offersContainer = view.findViewById(R.id.rewards_shop_offers);
        redemptionHistory = view.findViewById(R.id.rewards_redemption_history);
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
            renderRewardsShop();
        }
    }

    private void renderRewardsShop() {
        int available = preferences.getRewardPoints();
        points.setText(getString(R.string.points_format, available));
        lifetimePoints.setText(getString(R.string.rewards_lifetime_points_format,
                preferences.getLifetimeRewardPoints()));
        redeemedPoints.setText(getString(R.string.rewards_redeemed_points_format,
                preferences.getRedeemedPointsTotal()));

        offersContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (RewardsCatalog.Offer offer : RewardsCatalog.allOffers()) {
            View item = inflater.inflate(R.layout.item_rewards_shop_offer, offersContainer, false);
            TextView name = item.findViewById(R.id.rewards_offer_name);
            TextView description = item.findViewById(R.id.rewards_offer_description);
            TextView cost = item.findViewById(R.id.rewards_offer_cost);
            MaterialButton redeem = item.findViewById(R.id.rewards_offer_redeem);
            name.setText(offer.title);
            description.setText(offer.description);
            cost.setText(getString(R.string.rewards_offer_cost_format, offer.pointsCost,
                    offer.discountPercent));
            boolean canRedeem = available >= offer.pointsCost;
            redeem.setEnabled(canRedeem);
            redeem.setText(canRedeem ? R.string.rewards_redeem_action
                    : R.string.rewards_not_enough_points);
            redeem.setOnClickListener(v -> confirmRedemption(offer));
            offersContainer.addView(item);
        }

        List<AppPreferences.RewardRedemption> history = preferences.getRewardRedemptions();
        if (history.isEmpty()) {
            redemptionHistory.setText(R.string.rewards_history_empty);
        } else {
            SimpleDateFormat formatter = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
            StringBuilder text = new StringBuilder();
            int shown = Math.min(history.size(), 5);
            for (int i = 0; i < shown; i++) {
                AppPreferences.RewardRedemption item = history.get(i);
                if (i > 0) text.append("\n\n");
                text.append(getString(R.string.rewards_history_entry_format, item.title,
                        item.discountPercent, item.pointsCost,
                        formatter.format(new Date(item.redeemedAt))));
            }
            redemptionHistory.setText(text.toString());
        }
    }

    private void confirmRedemption(RewardsCatalog.Offer offer) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.rewards_confirm_title)
                .setMessage(getString(R.string.rewards_confirm_message,
                        offer.title, offer.discountPercent, offer.pointsCost))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.rewards_redeem_action, (dialog, which) -> {
                    boolean success = preferences.redeemReward(offer.id);
                    Toast.makeText(requireContext(), success ? R.string.rewards_redeem_success
                            : R.string.rewards_redeem_failed, Toast.LENGTH_LONG).show();
                    renderRewardsShop();
                })
                .show();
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
