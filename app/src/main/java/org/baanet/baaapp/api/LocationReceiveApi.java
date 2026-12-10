package org.baanet.baaapp.api;

import com.google.gson.Gson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;

import okhttp3.HttpUrl;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class LocationReceiveApi {
    private static final Gson GSON = new Gson();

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
            Page page = GSON.fromJson(requireBody(response).charStream(), Page.class);
            if (page == null || page.posts == null || page.posts.size() > 100) {
                throw new IOException("Invalid location page");
            }
            return page;
        }
    }

    public static void fetchPhoto(String token, long serverPostNo, Path destination) throws IOException {
        try (Response response = ApiClient.getSyncClient()
                .newCall(ApiRequest.authGet(ApiEndpoint.locationPhoto(serverPostNo), token)).execute();
                ResponseBody body = requireBody(response)) {
            long bytes = Files.copy(body.byteStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            if (bytes == 0 || (body.contentLength() >= 0 && body.contentLength() != bytes)) {
                throw new IOException("Incomplete location photo");
            }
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
