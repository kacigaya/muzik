package app.muzik.data;

import android.net.Uri;

import app.muzik.data.model.MusicCollection;
import app.muzik.data.model.Track;
import app.muzik.data.remote.youtube.AudioSource;
import app.muzik.data.remote.youtube.YouTube;

import org.json.JSONException;
import org.json.JSONObject;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.services.youtube.YoutubeJavaScriptPlayerManager;
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.zip.GZIPInputStream;

import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;

final class Smoke {
    static final String FIXTURE = "smoke.replay";
    static final String PLAYER = "player.json";
    private static final String QUERY = "Rick Astley Whenever You Need Somebody";

    static AudioSource run() throws InterruptedException {
        YoutubeParsingHelper.resetClientVersion();
        YoutubeJavaScriptPlayerManager.clearAllCaches();
        YoutubeParsingHelper.setNumberGenerator(new Random(1));
        YouTube youtube = YouTube.INSTANCE;
        EmptyCoroutineContext context = EmptyCoroutineContext.INSTANCE;
        List<MusicCollection> albums = BuildersKt.runBlocking(context, (scope, next) -> youtube.searchAlbums(QUERY, next));
        if (albums.isEmpty()) throw new AssertionError("Album search found nothing.");
        List<Track> tracks = BuildersKt.runBlocking(context, (scope, next) -> youtube.tracks(albums.get(0), next));
        if (tracks.size() < 4) throw new AssertionError("The album has fewer than four songs.");
        for (Track seed : tracks.subList(0, 4)) {
            List<Track> radio = BuildersKt.runBlocking(context, (scope, next) -> youtube.radio(seed, next));
            if (radio.isEmpty()) throw new AssertionError("Empty radio.");
        }
        AudioSource audio = youtube.audio(tracks.get(0), true);
        if (!audio.getUrl().startsWith("https://") || audio.getItag() <= 0) {
            throw new AssertionError("The audio lookup returned no stream.");
        }
        return audio;
    }

    static void replay(InputStream fixture, InputStream player) throws IOException, JSONException {
        JSONObject responses = new JSONObject(read(new GZIPInputStream(fixture)));
        responses.put("player-lYBUbBu4W08", read(player));
        NewPipe.init(new Downloader() {
            @Override
            public Response execute(Request request) throws IOException {
                String endpoint = Uri.parse(request.url()).getLastPathSegment();
                String key = endpoint;
                try {
                    byte[] data = request.dataToSend();
                    if (data != null) {
                        JSONObject body = new JSONObject(new String(data, StandardCharsets.UTF_8));
                        if ("next".equals(endpoint) || "player".equals(endpoint)) {
                            key += "-" + body.getString("videoId");
                        } else if ("browse".equals(endpoint) && body.has("continuation")) {
                            key = "browse-continuation";
                        }
                    }
                    return new Response(200, "OK", Collections.emptyMap(), responses.getString(key), request.url());
                } catch (JSONException error) {
                    throw new IOException("No recorded response for " + endpoint, error);
                }
            }
        });
    }

    private static String read(InputStream source) throws IOException {
        try (InputStream input = source) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toString("UTF-8");
        }
    }
}
