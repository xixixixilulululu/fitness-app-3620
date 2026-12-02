package edu.kean.fitnessapp.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import edu.kean.fitnessapp.model.TrainerVideo;

public class TrainerVideoRepositoryTest {
    @Test
    public void youtubeShareFormatsUseOneVideoAndItsOriginalCover() {
        String id = "xOqGI7EDe6U";
        String canonical = "https://www.youtube.com/watch?v=" + id;
        String[] links = {
                canonical + "&t=15s",
                " https://youtu.be/" + id + "?si=share ",
                "youtube.com/shorts/" + id,
                "https://m.youtube.com/live/" + id,
                "https://www.youtube-nocookie.com/embed/" + id
        };
        for (String link : links) {
            TrainerVideo video = TrainerVideoRepository.parseYouTubeLink(link);
            assertNotNull(link, video);
            assertEquals(id, video.getId());
            assertEquals(canonical, video.getUrl());
            assertEquals("https://i.ytimg.com/vi/" + id + "/hqdefault.jpg", video.getThumbnailUrl());
        }
    }

    @Test
    public void rejectsPlaylistsForeignHostsAndInvalidVideoIds() {
        assertNull(TrainerVideoRepository.parseYouTubeLink("https://www.youtube.com/playlist?list=demo"));
        assertNull(TrainerVideoRepository.parseYouTubeLink("https://youtube.com.example.test/watch?v=xOqGI7EDe6U"));
        assertNull(TrainerVideoRepository.parseYouTubeLink("https://youtu.be/not-a-video-id"));
    }
}
