package org.baanet.baaapp.api;

import org.junit.Test;

import java.io.IOException;

import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class LocationReceiveApiTest {
    @Test
    public void acceptsValidPage() throws IOException {
        LocationReceiveApi.Page page = fetch("{\"accountId\":\"account\",\"posts\":[{\"serverPostNo\":42}]}");
        assertEquals(42L, page.posts.get(0).serverPostNo);
    }

    @Test
    public void rejectsMalformedJsonAsIoError() {
        assertThrows(IOException.class, () -> fetch("{accountId:\"account\",\"posts\":[]}"));
    }

    @Test
    public void rejectsMissingAccountAndInvalidPosts() {
        assertThrows(IOException.class, () -> fetch("{\"posts\":[]}"));
        assertThrows(IOException.class, () -> fetch("{\"accountId\":\"account\",\"posts\":[null]}"));
        assertThrows(IOException.class, () -> fetch("{\"accountId\":\"account\",\"posts\":[{}]}"));
    }

    @Test
    public void rejectsDuplicatePostsInPage() {
        assertThrows(IOException.class, () -> fetch("{\"accountId\":\"account\",\"posts\":["
                + "{\"serverPostNo\":42},{\"serverPostNo\":42}]}"));
    }

    @Test
    public void acceptsCursorAtLastPostIncludingLegacyAndMissingTimestamps() throws IOException {
        assertEquals(1L, fetch(cursorPage(100, "\"2026/10/01 12:00:00\"", "2026-10-01 12:00:00", 1))
                .next.number);
        assertEquals("", fetch(cursorPage(100, "null", "", 1)).next.time);
    }

    @Test
    public void rejectsCursorThatCouldSkipPosts() {
        assertThrows(IOException.class, () -> fetch(cursorPage(100, "null", "", 2)));
        assertThrows(IOException.class, () -> fetch(cursorPage(100, "null", "2026-10-01 12:00:00", 1)));
        assertThrows(IOException.class, () -> fetch(cursorPage(99, "null", "", 1)));
        assertThrows(IOException.class, () -> fetch(cursorPage(0, "null", "", 1)));
    }

    private static String cursorPage(int size, String timestampJson, String cursorTime, long cursorNumber) {
        StringBuilder json = new StringBuilder("{\"accountId\":\"account\",\"posts\":[");
        for (int i = size; i > 0; i--) {
            if (i != size) json.append(',');
            json.append("{\"serverPostNo\":").append(i)
                    .append(",\"timestamp\":").append(timestampJson).append('}');
        }
        return json.append("],\"next\":{\"time\":\"").append(cursorTime)
                .append("\",\"number\":").append(cursorNumber).append("}}").toString();
    }

    private static LocationReceiveApi.Page fetch(String json) throws IOException {
        OkHttpClient original = ApiClient.getSyncClient();
        ApiClient.setSyncClientForTesting(original.newBuilder().addInterceptor(chain ->
                new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                        .code(200).message("OK").body(ResponseBody.create(json, null)).build()).build());
        try {
            return LocationReceiveApi.fetchPage("test-token", null, null, null);
        } finally {
            ApiClient.setSyncClientForTesting(original);
        }
    }
}
