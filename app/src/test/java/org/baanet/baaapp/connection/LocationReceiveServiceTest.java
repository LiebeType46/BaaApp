package org.baanet.baaapp.connection;

import org.baanet.baaapp.api.LocationReceiveApi.Post;
import org.baanet.baaapp.api.LocationReceiveApi.Page;
import org.baanet.baaapp.api.LocationReceiveApi.Cursor;
import org.baanet.baaapp.data.LocationDao;
import org.baanet.baaapp.data.LocationEntity;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.io.IOException;

import static org.junit.Assert.*;

public class LocationReceiveServiceTest {
    private static final String OWNER = "123e4567-e89b-12d3-a456-426614174000";
    private final Map<String, LocationEntity> rows = new HashMap<>();
    private final LocationDao dao = (LocationDao) Proxy.newProxyInstance(
            LocationDao.class.getClassLoader(), new Class<?>[]{LocationDao.class},
            (proxy, method, args) -> {
                if ("insertReceived".equals(method.getName())) {
                    LocationEntity row = (LocationEntity) args[0];
                    assertNull(rows.putIfAbsent(row.getLocalPostNo(), row));
                    return null;
                }
                if ("updateReceived".equals(method.getName())) return null;
                if ("findByPostNoAndOwner".equals(method.getName())) {
                    LocationEntity row = rows.get(args[0]);
                    return row != null && args[1].equals(row.getOwnerPublicId()) ? row : null;
                }
                return rows.values().stream().filter(row -> args[0].equals(row.getOwnerPublicId()))
                        .filter(row -> {
                            switch (method.getName()) {
                                case "findByServerPostNo":
                                    return args[1].equals(row.getServerPostNo());
                                case "findSentLegacyPost":
                                    return args[1].equals(row.getLegacyLocalPostNo())
                                            && row.getServerPostNo() == null && row.isUploadFlg();
                                default:
                                    throw new AssertionError(method.getName());
                            }
                        }).findFirst().orElse(null);
            });

    @Test
    public void repeatedReceiveUsesServerNumberEvenAfterServerGetsUuid() {
        Post post = post();
        LocationEntity restored = LocationReceiveService.savePost(dao, OWNER, post);
        assertTrue(restored.isUploadFlg());
        assertTrue(restored.isPostNoSynced());
        assertEquals("2026-10-01 12:00:00", restored.getTimestamp());
        assertNull(restored.getPhotoUri());

        post.localPostNo = java.util.UUID.randomUUID().toString();
        post.memo = "updated by server";
        assertSame(restored, LocationReceiveService.savePost(dao, OWNER, post));
        assertEquals("updated by server", restored.getMemo());
        assertEquals(1, rows.size());
    }

    @Test
    public void pendingLocalChangesSurviveReceive() {
        Post post = post();
        LocationEntity restored = LocationReceiveService.savePost(dao, OWNER, post);
        restored.setMemo("local changes");
        restored.setUploadFlg(false);

        assertNull(LocationReceiveService.savePost(dao, OWNER, post));
        assertEquals("local changes", restored.getMemo());
        assertFalse(restored.isUploadFlg());
    }

    @Test
    public void sharedLegacyNumberDoesNotMergeDifferentPosts() {
        Post post = post();
        LocationEntity unrelated = new LocationEntity("DAILY", null, 35, 139,
                post.timestamp, "different", true, null);
        unrelated.setOwnerPublicId(OWNER);
        unrelated.setLegacyLocalPostNo(post.legacyLocalPostNo);
        rows.put(unrelated.getLocalPostNo(), unrelated);

        assertNotSame(unrelated, LocationReceiveService.savePost(dao, OWNER, post));
        assertNull(unrelated.getServerPostNo());
        assertEquals(2, rows.size());
    }

    private static Post post() {
        Post post = new Post();
        post.serverPostNo = 42;
        post.legacyLocalPostNo = 7;
        post.category = "DAILY";
        post.latitude = 35;
        post.longitude = 139;
        post.timestamp = "2026/10/01 12:00:00";
        post.memo = "original";
        return post;
    }

    @Test
    public void retryAfterSecondPageFailureDoesNotDuplicateFirstPage() throws IOException {
        Post first = post();
        Post second = post();
        second.serverPostNo = 41;
        second.legacyLocalPostNo = null;
        Page page = page(OWNER, first);
        page.next = new Cursor();
        page.next.time = "2026-10-01 12:00:00";
        page.next.number = 42;
        java.util.function.Consumer<Page> save = batch -> {
            for (Post item : batch.posts) LocationReceiveService.savePost(dao, OWNER, item);
        };
        assertThrows(IOException.class, () -> LocationReceiveService.forEachPage(OWNER, true, cursor -> {
            if (cursor == null) return page;
            throw new IOException("Network interrupted");
        }, save));
        assertEquals(1, rows.size());
        LocationReceiveService.forEachPage(OWNER, true,
                cursor -> cursor == null ? page : page(OWNER, second), save);
        assertEquals(2, rows.size());
    }

    @Test
    public void foreignAccountPageNeverReachesStorage() {
        assertThrows(IOException.class, () -> LocationReceiveService.forEachPage(OWNER, true,
                cursor -> page("other", post()), ignored -> fail("Unexpected write")));
    }

    private static Page page(String owner, Post post) {
        Page page = new Page();
        page.accountId = owner;
        page.posts = List.of(post);
        return page;
    }
}
