package edu.kean.fitnessapp.ui.plan;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import edu.kean.fitnessapp.R;
import edu.kean.fitnessapp.model.TrainerVideo;

final class TrainerVideoMedia {
    interface MetadataListener {
        void onMetadata(TrainerVideo video);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService NETWORK = Executors.newFixedThreadPool(3);
    private static final LruCache<String, Bitmap> COVERS = new LruCache<String, Bitmap>(4 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };

    private TrainerVideoMedia() { }

    static boolean open(Context context, TrainerVideo video) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(video.getUrl()));
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException error) {
            Toast.makeText(context, R.string.trainer_video_open_error, Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    static void loadCover(ImageView image, TrainerVideo video) {
        String id = video.getId();
        image.setTag(id);
        Bitmap cached = COVERS.get(id);
        if (cached != null) {
            showCover(image, cached);
            return;
        }
        image.setScaleType(ImageView.ScaleType.CENTER);
        image.setImageResource(R.drawable.trainer_video_play);
        WeakReference<ImageView> target = new WeakReference<>(image);
        NETWORK.execute(() -> {
            Bitmap cover = fetchCover(video);
            if (cover != null) {
                COVERS.put(id, cover);
                MAIN.post(() -> {
                    ImageView current = target.get();
                    if (current != null && id.equals(current.getTag())) {
                        showCover(current, cover);
                    }
                });
            }
        });
    }

    static void loadMetadata(TrainerVideo video, MetadataListener listener) {
        NETWORK.execute(() -> {
            HttpURLConnection connection = null;
            try {
                String source = URLEncoder.encode(video.getUrl(), "UTF-8");
                connection = connect("https://www.youtube.com/oembed?format=json&url=" + source);
                try (InputStream stream = connection.getInputStream()) {
                    ByteArrayOutputStream response = new ByteArrayOutputStream();
                    byte[] buffer = new byte[2048];
                    int count;
                    while ((count = stream.read(buffer)) != -1) {
                        if (response.size() + count > 32768) return;
                        response.write(buffer, 0, count);
                    }
                    JSONObject metadata = new JSONObject(response.toString("UTF-8"));
                    TrainerVideo enriched = video.withMetadata(
                            metadata.optString("title"), metadata.optString("author_name"));
                    MAIN.post(() -> listener.onMetadata(enriched));
                }
            } catch (IOException | JSONException ignored) {
                // The canonical link is already saved when the metadata service is unavailable.
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static Bitmap fetchCover(TrainerVideo video) {
        HttpURLConnection connection = null;
        try {
            connection = connect(video.getThumbnailUrl());
            try (InputStream stream = connection.getInputStream()) {
                return BitmapFactory.decodeStream(stream);
            }
        } catch (IOException ignored) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static HttpURLConnection connect(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        connection.setInstanceFollowRedirects(false);
        return connection;
    }

    private static void showCover(ImageView image, Bitmap bitmap) {
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageBitmap(bitmap);
    }
}
