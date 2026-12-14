package org.baanet.baaapp.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import org.baanet.baaapp.common.PostTimestamp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import okhttp3.HttpUrl;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class LocationReceiveApi {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Gson GSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    private LocationReceiveApi() { }

    public static Page fetchPage(String token, String from, String to, Cursor cursor) throws IOException {
        HttpUrl.Builder url = Objects.requireNonNull(HttpUrl.parse(ApiConfig.BASE_URL + ApiEndpoint.LOCATIONS))
                .newBuilder();
        if (from != null) url.addQueryParameter("from", from);
        if (to != null) url.addQueryParameter("to", to);
        if (cursor != null) {
            url.addQueryParameter("beforeTime", cursor.time);
            url.addQueryParameter("beforeNo", Long.toString(cursor.number));
        }
        try (Response response = ApiClient.getSyncClient()
                .newCall(ApiRequest.authGet(url.build(), token)).execute()) {
            Page page = readPage(requireBody(response));
            if (page == null || page.accountId == null || page.accountId.trim().isEmpty()
                    || page.posts == null || page.posts.size() > MAX_PAGE_SIZE) {
                throw new IOException("Invalid location page");
            }
            Set<Long> numbers = new HashSet<>();
            for (Post post : page.posts) {
                if (post == null || post.serverPostNo <= 0 || !numbers.add(post.serverPostNo)) {
                    throw new IOException("Invalid or duplicate server post number");
                }
            }
            if (page.next != null) {
                validateNextCursor(page);
            }
            return page;
        }
    }

    private static void validateNextCursor(Page page) throws IOException {
        if (page.posts.size() != MAX_PAGE_SIZE) {
            throw new IOException("Unexpected cursor on a partial location page");
        }
        Post last = page.posts.get(page.posts.size() - 1);
        // Match the server sort key, including legacy timestamps and the null timestamp bucket.
        String time = last.timestamp == null ? "" : PostTimestamp.normalize(last.timestamp);
        if (page.next.number != last.serverPostNo || !time.equals(page.next.time)) {
            throw new IOException("Location cursor does not match the last post");
        }
    }

    private static Page readPage(ResponseBody body) throws IOException {
        try {
            return GSON.fromJson(body.charStream(), Page.class);
        } catch (JsonParseException e) {
            throw new IOException("Invalid location page JSON", e);
        }
    }

    public static void fetchPhoto(String token, long serverPostNo, Path destination) throws IOException {
        Path target = destination.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "receive_", ".tmp");
        try (Response response = ApiClient.getSyncClient()
                .newCall(ApiRequest.authGet(ApiEndpoint.locationPhoto(serverPostNo), token)).execute();
                ResponseBody body = requireBody(response)) {
            long bytes = Files.copy(body.byteStream(), temp, StandardCopyOption.REPLACE_EXISTING);
            if (bytes == 0 || (body.contentLength() >= 0 && body.contentLength() != bytes)) {
                throw new IOException("Incomplete location photo");
            }
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static ResponseBody requireBody(Response response) throws IOException {
        if (!response.isSuccessful() || response.body() == null) {
            throw new IOException("HTTP " + response.code());
        }
        return response.body();
    }

    public static final class Page {
        public String accountId;
        public List<Post> posts;
        public Cursor next;
    }

    public static final class Cursor {
        public String time;
        public long number;
    }

    public static final class Post {
        public long serverPostNo;
        public String localPostNo;
        public Integer legacyLocalPostNo;
        public String category;
        public String subCategory;
        public double latitude;
        public double longitude;
        public String timestamp;
        public String memo;
        public boolean hasPhoto;
    }
}
