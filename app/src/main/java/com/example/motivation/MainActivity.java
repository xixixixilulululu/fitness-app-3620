package com.example.motivation;

import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {


    private Button mYesButton;
    private Button mNoButton;
    private TextView mResponseMessage;
    private TextView mBackButton;
    private TextView mBadgeTitle;
    private TextView mBadgeDescription;
    private TextView mStreakText;
    private TextView mMotivationalQuote;


    private SharedPreferences mPreferences;
    private int mStreak;


    private String[] mQuotes = {
            "Small progress every day adds up to big results.",
            "Your only limit is you.",
            "Don't stop when you're tired. Stop when you're done.",
            "Believe in yourself and keep moving forward.",
            "Every workout brings you one step closer.",
            "Stronger than yesterday.",
            "Your future self will thank you for starting today.",
            "Progress takes time. Keep showing up.",
            "Make yourself proud.",
            "A healthy body starts with a healthy mindset."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        mYesButton = findViewById(R.id.yesButton);
        mNoButton = findViewById(R.id.noButton);
        mResponseMessage = findViewById(R.id.responseMessage);
        mBackButton = findViewById(R.id.backButton);
        mBadgeTitle = findViewById(R.id.badgeTitle);
        mBadgeDescription = findViewById(R.id.badgeDescription);
        mStreakText = findViewById(R.id.streakText);
        mMotivationalQuote = findViewById(R.id.motivationalQuote);


        mPreferences = getSharedPreferences("FlourishData", MODE_PRIVATE);

        mStreak = mPreferences.getInt("streak", 0);

        updateStreak();
        updateBadge();
        updateQuote();


        mYesButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                completeFitnessGoal();

            }
        });


        mNoButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                mResponseMessage.setText(
                        "That's okay! Tomorrow is a new opportunity. Keep going! ❤️"
                );

            }
        });


        mBackButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

    }


    private void completeFitnessGoal() {

        String today = new SimpleDateFormat(
                "yyyyMMdd", Locale.US
        ).format(new Date());

        String lastCompleted = mPreferences.getString(
                "lastCompleted", ""
        );

        if (today.equals(lastCompleted)) {

            mResponseMessage.setText(
                    "You already completed today's goal! Great job! 💪"
            );

            return;
        }


        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -1);

        String yesterday = new SimpleDateFormat(
                "yyyyMMdd", Locale.US
        ).format(calendar.getTime());


        if (lastCompleted.equals(yesterday)) {
            mStreak++;
        } else {
            mStreak = 1;
        }


        mPreferences.edit()
                .putInt("streak", mStreak)
                .putString("lastCompleted", today)
                .apply();


        updateStreak();
        updateBadge();

        mResponseMessage.setText(
                "Great job! You completed today's fitness goal! 💪"
        );

    }


    private void updateStreak() {

        mStreakText.setText("Streak: " + mStreak + " Days");

    }

    private void updateBadge() {

        if (mStreak >= 365) {

            mBadgeTitle.setText("Yearly Champion");
            mBadgeDescription.setText("🏆 One year of dedication!");

        } else if (mStreak >= 180) {

            mBadgeTitle.setText("Half-Year Hero");
            mBadgeDescription.setText("💎 Six months of hard work!");

        } else if (mStreak >= 90) {

            mBadgeTitle.setText("3-Month Legend");
            mBadgeDescription.setText("🥇 90 days of commitment!");

        } else if (mStreak >= 30) {

            mBadgeTitle.setText("Monthly Champion");
            mBadgeDescription.setText("🥈 One month of progress!");

        } else if (mStreak >= 7) {

            mBadgeTitle.setText("Week Warrior");
            mBadgeDescription.setText("🥉 Seven days of consistency!");

        } else if (mStreak >= 1) {

            mBadgeTitle.setText("Getting Started");
            mBadgeDescription.setText("🌱 Keep growing every day!");

        } else {

            mBadgeTitle.setText("New Journey");
            mBadgeDescription.setText("Start your fitness journey today!");

        }

    }


    private void updateQuote() {

        Calendar calendar = Calendar.getInstance();

        int day = calendar.get(Calendar.DAY_OF_YEAR);

        int quoteNumber = day % mQuotes.length;

        mMotivationalQuote.setText(
                "\"" + mQuotes[quoteNumber] + "\""
        );

    }

}
