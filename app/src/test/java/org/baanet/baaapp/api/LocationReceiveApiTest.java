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
