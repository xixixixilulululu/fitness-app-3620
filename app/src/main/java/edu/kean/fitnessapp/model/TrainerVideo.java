package edu.kean.fitnessapp.model;

public final class TrainerVideo {
    private final String id;
    private final String creator;
    private final String title;
    private final int minutes;
    private final String url;

    public TrainerVideo(String id, String creator, String title, int minutes, String url) {
        this.id = id;
        this.creator = creator;
        this.title = title;
        this.minutes = minutes;
        this.url = url;
    }

    public String getId() { return id; }
    public String getCreator() { return creator; }
    public String getTitle() { return title; }
    public int getMinutes() { return minutes; }
    public String getUrl() { return url; }

    public String getThumbnailUrl() {
        return "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg";
    }

    public TrainerVideo withMetadata(String title, String creator) {
        return new TrainerVideo(id, metadataOrFallback(creator, this.creator),
                metadataOrFallback(title, this.title), minutes, url);
    }

    private static String metadataOrFallback(String metadata, String fallback) {
        if (metadata == null) {
            return fallback;
        }
        String text = metadata.replaceAll("[\\p{Cc}\\p{Cf}]", " ").trim();
        if (text.isEmpty()) {
            return fallback;
        }
        int maxLength = 120;
        return text.codePointCount(0, text.length()) > maxLength
                ? text.substring(0, text.offsetByCodePoints(0, maxLength)) : text;
    }
}
