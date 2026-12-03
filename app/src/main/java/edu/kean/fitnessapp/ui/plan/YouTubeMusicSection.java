package edu.kean.fitnessapp.ui.plan;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Rect;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.lang.ref.WeakReference;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.data.MusicLinkRepository;
import edu.kean.fitnessapp.data.MusicPlanPreferences;
import edu.kean.fitnessapp.data.TrainerVideoRepository;
import edu.kean.fitnessapp.model.TrainerVideo;

/** Shows saved YouTube tracks and schedules them in the workout plan. */
public final class YouTubeMusicSection extends LinearLayout {
    public interface Listener {
        void play(TrainerVideo video);
    }

    private final MusicPlanPreferences preferences;
    private final LayoutInflater inflater;
    private final LinearLayout trackItems;
    private final TextInputEditText linkInput;
    private final TextInputLayout linkField;
    private final Map<String, View> rows = new LinkedHashMap<>();
    private final Set<String> metadataRequested = new HashSet<>();
    private Listener onPlay;
    private DatePickerDialog datePicker;

    public YouTubeMusicSection(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        preferences = new MusicPlanPreferences(context.getApplicationContext());
        inflater = LayoutInflater.from(context);
        inflater.inflate(R.layout.youtube_music_section, this, true);
        trackItems = findViewById(R.id.youtube_music_tracks);
        linkInput = findViewById(R.id.youtube_music_link);
        linkField = findViewById(R.id.youtube_music_link_field);
        findViewById(R.id.youtube_music_import_button).setOnClickListener(view -> importTrack());
        linkInput.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            importTrack();
            return true;
        });
        linkInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                linkField.setError(null);
            }

            @Override
            public void afterTextChanged(Editable text) { }
        });
    }

    public void setOnPlay(@Nullable Listener listener) {
        onPlay = listener;
    }

    @Nullable
    public View findTrackRow(String trackId) {
        return rows.get(trackId);
    }

    public void refresh() {
        Map<String, TrainerVideo> tracks = new LinkedHashMap<>();
        for (TrainerVideo track : MusicLinkRepository.getFeaturedTracks()) {
            tracks.put(track.getId(), track);
        }
        for (TrainerVideo track : preferences.getImportedTracks()) {
            if (!tracks.containsKey(track.getId())) {
                tracks.put(track.getId(), track);
                requestMetadata(track);
            }
        }

        removeUnavailableRows(tracks);
        Set<String> addedToday = new HashSet<>(preferences.getTrackIds(Calendar.getInstance()));
        int position = 0;
        for (TrainerVideo track : tracks.values()) {
            View row = rows.get(track.getId());
            if (row == null) {
                row = inflater.inflate(R.layout.youtube_music_track_item, trackItems, false);
                rows.put(track.getId(), row);
                trackItems.addView(row, position);
                TrainerVideoMedia.loadCover((ImageView) row.findViewById(R.id.youtube_music_cover), track);
            } else if (trackItems.indexOfChild(row) != position) {
                trackItems.removeView(row);
                trackItems.addView(row, position);
            }
            bindTrackRow(row, track, addedToday.contains(track.getId()));
            position++;
        }
    }

    private void removeUnavailableRows(Map<String, TrainerVideo> tracks) {
        Iterator<Map.Entry<String, View>> iterator = rows.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, View> entry = iterator.next();
            if (!tracks.containsKey(entry.getKey())) {
                trackItems.removeView(entry.getValue());
                iterator.remove();
            }
        }
    }

    private void bindTrackRow(View row, TrainerVideo track, boolean addedToday) {
        Context context = getContext();
        TextView title = row.findViewById(R.id.youtube_music_track_title);
        TextView details = row.findViewById(R.id.youtube_music_track_details);
        title.setText(track.getTitle());
        String creator = track.getCreator().isEmpty()
                ? context.getString(R.string.trainer_video_source) : track.getCreator();
        details.setText(track.getMinutes() == 0 ? creator
                : context.getString(R.string.trainer_video_creator_duration, creator, track.getMinutes()));

        MaterialButton play = row.findViewById(R.id.youtube_music_play_button);
        play.setContentDescription(context.getString(R.string.youtube_music_play_description, track.getTitle()));
        play.setOnClickListener(view -> {
            if (onPlay != null) onPlay.play(track);
        });

        MaterialButton add = row.findViewById(R.id.youtube_music_add_button);
        add.setText(addedToday ? R.string.youtube_music_added : R.string.youtube_music_add);
        add.setEnabled(!addedToday);
        add.setContentDescription(context.getString(addedToday ? R.string.youtube_music_added_description
                : R.string.youtube_music_add_description, track.getTitle()));
        add.setOnClickListener(view -> {
            boolean added = preferences.addTrackForToday(track.getId());
            showMessage(added ? R.string.youtube_music_added_message : R.string.youtube_music_already_added);
            refresh();
        });

        MaterialButton chooseDate = row.findViewById(R.id.youtube_music_choose_date_button);
        chooseDate.setContentDescription(context.getString(R.string.music_choose_date_description,
                track.getTitle()));
        chooseDate.setOnClickListener(view -> chooseWorkoutDate(track));
    }

    private void chooseWorkoutDate(TrainerVideo track) {
        if (datePicker != null) datePicker.dismiss();
        datePicker = MusicPlanDatePicker.show(getContext(), preferences, track.getId(), this::refresh);
        datePicker.setOnDismissListener(dialog -> {
            if (datePicker == dialog) datePicker = null;
        });
    }

    @Override
    protected void onDetachedFromWindow() {
        if (datePicker != null) {
            datePicker.dismiss();
            datePicker = null;
        }
        super.onDetachedFromWindow();
    }

    private void importTrack() {
        Editable input = linkInput.getText();
        TrainerVideo track = TrainerVideoRepository.parseYouTubeLink(input == null ? "" : input.toString());
        if (track == null) {
            linkField.setError(getContext().getString(R.string.youtube_music_invalid_link));
            linkInput.requestFocus();
            return;
        }

        boolean saved = !rows.containsKey(track.getId()) && preferences.importTrack(track);
        linkInput.setText("");
        InputMethodManager inputManager = (InputMethodManager) getContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (inputManager != null) {
            inputManager.hideSoftInputFromWindow(linkInput.getWindowToken(), 0);
        }
        linkInput.clearFocus();
        refresh();
        showMessage(saved ? R.string.youtube_music_imported : R.string.youtube_music_already_saved);
        View row = findTrackRow(track.getId());
        if (row != null) {
            row.post(() -> {
                Rect bounds = new Rect();
                row.getDrawingRect(bounds);
                row.requestRectangleOnScreen(bounds, false);
            });
        }
    }

    private void requestMetadata(TrainerVideo track) {
        if (!track.getCreator().isEmpty() || !metadataRequested.add(track.getId())) return;

        WeakReference<YouTubeMusicSection> target = new WeakReference<>(this);
        MusicPlanPreferences store = preferences;
        TrainerVideoMedia.loadMetadata(track, enriched -> {
            store.updateImportedTrack(enriched);
            YouTubeMusicSection section = target.get();
            if (section != null && section.isAttachedToWindow()) section.refresh();
        });
    }

    private void showMessage(int message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }
}
