package edu.kean.fitnessapp.data;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import edu.kean.fitnessapp.model.TrainerVideo;

public final class MusicLinkRepository {
    private static final List<TrainerVideo> FEATURED_TRACKS = Collections.unmodifiableList(Arrays.asList(
            new TrainerVideo("3nQNiWdeH2Q", "Janji feat. Johnning", "Heroes Tonight", 0,
                    "https://www.youtube.com/watch?v=3nQNiWdeH2Q"),
            new TrainerVideo("TW9d8vYrVFQ", "Elektronomia", "Sky High", 0,
                    "https://www.youtube.com/watch?v=TW9d8vYrVFQ")
    ));

    private MusicLinkRepository() { }

    public static List<TrainerVideo> getFeaturedTracks() {
        return FEATURED_TRACKS;
    }

    @Nullable
    public static TrainerVideo findById(@Nullable String id) {
        for (TrainerVideo track : FEATURED_TRACKS) {
            if (track.getId().equals(id)) {
                return track;
            }
        }
        return null;
    }
}
