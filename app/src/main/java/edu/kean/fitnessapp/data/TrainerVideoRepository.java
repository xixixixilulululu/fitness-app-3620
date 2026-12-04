package edu.kean.fitnessapp.data;

import androidx.annotation.Nullable;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import edu.kean.fitnessapp.model.TrainerVideo;

public final class TrainerVideoRepository {
    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final String WATCH_PREFIX = "https://www.youtube.com/watch?v=";
    static final String IMPORTED_VIDEO_TITLE = "YouTube workout";

    private static final List<TrainerVideo> VIDEOS = Collections.unmodifiableList(Arrays.asList(
            new TrainerVideo("1f8yoFFdkcY", "Pamela Reif", "Beginner Ab Workout", 10,
                    WATCH_PREFIX + "1f8yoFFdkcY"),
            new TrainerVideo("FGFfqCjtmS8", "Pamela Reif", "Beginner Full Body Workout", 10,
                    WATCH_PREFIX + "FGFfqCjtmS8")
    ));

    private TrainerVideoRepository() { }

    public static List<TrainerVideo> getVideos() {
        return VIDEOS;
    }

    @Nullable
    public static TrainerVideo findById(String id) {
        for (TrainerVideo video : VIDEOS) {
            if (video.getId().equals(id)) {
                return video;
            }
        }
        return null;
    }

    @Nullable
    public static TrainerVideo parseYouTubeLink(String link) {
        if (link == null || link.trim().isEmpty()) {
            return null;
        }
        String target = link.trim();
        if (!target.contains("://")) {
            target = "https://" + target;
        }

        try {
            URI uri = new URI(target);
            String host = uri.getHost();
            String scheme = uri.getScheme();
            if (host == null || uri.getRawUserInfo() != null || uri.getPort() != -1
                    || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))) {
                return null;
            }
            host = host.toLowerCase(Locale.ROOT);
            String path = uri.getPath();
            String[] segments = path.split("/");
            if ("youtu.be".equals(host) || "www.youtu.be".equals(host)) {
                return segments.length == 2 ? videoForId(segments[1]) : null;
            }
            if ("youtube.com".equals(host) || "www.youtube.com".equals(host)
                    || "m.youtube.com".equals(host) || "music.youtube.com".equals(host)) {
                if ("/watch".equals(path) || "/watch/".equals(path)) {
                    return videoForId(watchId(uri.getRawQuery()));
                }
                if (segments.length == 3 && ("shorts".equals(segments[1])
                        || "live".equals(segments[1]) || "embed".equals(segments[1]))) {
                    return videoForId(segments[2]);
                }
            }
            if (("youtube-nocookie.com".equals(host) || "www.youtube-nocookie.com".equals(host))
                    && segments.length == 3 && "embed".equals(segments[1])) {
                return videoForId(segments[2]);
            }
        } catch (URISyntaxException ignored) {
            return null;
        }
        return null;
    }

    @Nullable
    static TrainerVideo videoForId(String id) {
        if (id == null || !VIDEO_ID.matcher(id).matches()) {
            return null;
        }
        TrainerVideo curated = findById(id);
        return curated == null
                ? new TrainerVideo(id, "", IMPORTED_VIDEO_TITLE, 0, WATCH_PREFIX + id)
                : curated;
    }

    @Nullable
    private static String watchId(String query) {
        if (query != null) {
            for (String parameter : query.split("&")) {
                if (parameter.startsWith("v=")) {
                    return parameter.substring(2);
                }
            }
        }
        return null;
    }
}
