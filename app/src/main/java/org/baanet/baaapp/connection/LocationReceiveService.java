package org.baanet.baaapp.connection;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.baanet.baaapp.api.LocationReceiveApi;
import org.baanet.baaapp.api.LocationReceiveApi.Cursor;
import org.baanet.baaapp.api.LocationReceiveApi.Post;
import org.baanet.baaapp.common.LanguageService;
import org.baanet.baaapp.common.MainCategoryConverter;
import org.baanet.baaapp.data.AppDatabase;
import org.baanet.baaapp.data.LocationDao;
import org.baanet.baaapp.data.LocationEntity;
import org.baanet.baaapp.photo.PhotoService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

public final class LocationReceiveService {
    private static final String TAG = "BaaReceive";

    private LocationReceiveService() { }

    public static void receive(Context context, String from, String to, boolean restoreAll,
                               Consumer<String> callback) {
        Context app = context.getApplicationContext();
        LanguageService language = LanguageService.get(app);
        Map<String, ?> session = app.getSharedPreferences("baa_prefs", Context.MODE_PRIVATE).getAll();
        String token = (String) session.get("token");
        String accountId = (String) session.get("public_id");
        if (token == null || token.trim().isEmpty() || accountId == null || accountId.trim().isEmpty()) {
            callback.accept(language.t("sync.no_login"));
            return;
        }
        if (SvConnectService.executionState.request(false, token) != SyncExecutionState.RequestResult.STARTED) {
            callback.accept(language.t("sync.already_syncing"));
            return;
        }
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Result result = new Result();
            boolean completed = false;
            try {
                AutoSyncService.recordSyncStarted(app);
                receivePages(app, token, accountId.trim(), restoreAll ? null : from, restoreAll ? null : to,
                        restoreAll || from != null || to != null, result);
                completed = true;
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Receive sync interrupted", e);
            } finally {
                boolean success = completed;
                main.post(() -> {
                    SvConnectService.finishSync(app, true);
                    callback.accept(language.format(success ? "receive.complete" : "receive.interrupted",
                            result.saved, result.photos, result.photoFailures, result.skipped));
                });
            }
        }, "location-receive").start();
    }

    private static void receivePages(Context app, String token, String owner, String from, String to,
                                     boolean allPages, Result result) throws IOException {
        AppDatabase db = AppDatabase.getInstance(app);
        Cursor cursor = null;
        do {
            LocationReceiveApi.Page page = LocationReceiveApi.fetchPage(token, from, to, cursor);
            if (!owner.equalsIgnoreCase(page.accountId)) {
                throw new IOException("Location page account does not match the session");
            }
            if (page.next != null && (page.next.time == null || page.next.number <= 0
                    || page.posts.isEmpty() || !isEarlier(page.next, cursor))) {
                throw new IOException("Invalid pagination cursor");
            }
            List<LocationEntity> photos = new ArrayList<>();
            int[] saved = {0};
            db.runInTransaction(() -> {
                for (Post post : page.posts) {
                    LocationEntity local = savePost(db.locationDao(), owner, post);
                    if (local == null) continue;
                    saved[0]++;
                    if (post.hasPhoto && !hasLocalPhoto(app, local.getPhotoUri())) {
                        photos.add(local);
                    }
                }
            });
            result.saved += saved[0];
            result.skipped += page.posts.size() - saved[0];
            for (LocationEntity post : photos) {
                try {
                    if (receivePhoto(app, db.locationDao(), token, owner, post)) result.photos++;
                } catch (IOException e) {
                    result.photoFailures++;
                    Log.w(TAG, "Photo download failed for serverPostNo=" + post.getServerPostNo(), e);
                }
            }
            cursor = page.next;
        } while (allPages && cursor != null);
    }

    private static boolean isEarlier(Cursor next, Cursor previous) {
        if (previous == null) return true;
        int order = next.time.compareTo(previous.time);
        return order < 0 || (order == 0 && next.number < previous.number);
    }

    static LocationEntity savePost(LocationDao dao, String owner, Post post) {
        if (post == null || post.serverPostNo <= 0 || post.category == null) {
            throw new IllegalArgumentException("Invalid server post");
        }
        // Legacy rows have no server UUID yet. Derive a stable local UUID on every device.
        String postNo = post.localPostNo == null
                ? UUID.nameUUIDFromBytes(("baa-server-post:" + owner + ":" + post.serverPostNo)
                        .getBytes(StandardCharsets.UTF_8)).toString()
                : UUID.fromString(post.localPostNo).toString();
        LocationEntity local = dao.findByServerPostNo(owner, post.serverPostNo);
        if (local == null) local = dao.findByPostNoAndOwner(postNo, owner);
        if (local == null && post.legacyLocalPostNo != null) {
            LocationEntity legacy = dao.findSentLegacyPost(owner, post.legacyLocalPostNo);
            if (matchesLegacy(legacy, post)) local = legacy;
        }
        String timestamp = normalizeTimestamp(post.timestamp);
        if (local == null) {
            local = new LocationEntity(post.category, post.subCategory, post.latitude, post.longitude,
                    timestamp, post.memo, true, null);
            local.setLocalPostNo(postNo);
            local.setOwnerPublicId(owner);
            local.setServerPostNo(post.serverPostNo);
            local.setPostNoSynced(true);
            dao.insertReceived(local);
        } else {
            if (!local.isUploadFlg() || (local.getServerPostNo() != null
                    && local.getServerPostNo() != post.serverPostNo)) return null;
            local.setCategory(post.category);
            local.setSubCategory(post.subCategory);
            local.setLatitude(post.latitude);
            local.setLongitude(post.longitude);
            local.setTimestamp(timestamp);
            local.setMemo(post.memo);
            local.setServerPostNo(post.serverPostNo);
            local.setPostNoSynced(true);
            dao.updateReceived(local);
        }
        return local;
    }

    private static boolean matchesLegacy(LocationEntity local, Post post) {
        return local != null
                && Objects.equals(local.getCategory(), MainCategoryConverter.normalizeCategoryIdOrDefault(post.category))
                && Objects.equals(normalizeTimestamp(local.getTimestamp()), normalizeTimestamp(post.timestamp))
                && Double.compare(local.getLatitude(), post.latitude) == 0
                && Double.compare(local.getLongitude(), post.longitude) == 0
                && Objects.equals(trimToNull(local.getSubCategory()), trimToNull(post.subCategory))
                && Objects.equals(trimToNull(local.getMemo()), trimToNull(post.memo));
    }

    private static String trimToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private static String normalizeTimestamp(String timestamp) {
        return timestamp == null ? null : timestamp.replace('/', '-');
    }

    private static boolean hasLocalPhoto(Context app, String path) {
        if (path == null || !path.startsWith(PhotoService.PHOTO_DIR + "/")) return false;
        Path root = app.getFilesDir().toPath().resolve(PhotoService.PHOTO_DIR);
        Path photo = app.getFilesDir().toPath().resolve(path).normalize();
        return photo.startsWith(root) && Files.isRegularFile(photo);
    }

    private static boolean receivePhoto(Context app, LocationDao dao, String token, String owner,
                                        LocationEntity post) throws IOException {
        long serverPostNo = post.getServerPostNo();
        String relative = PhotoService.PHOTO_DIR + "/server_" + UUID.fromString(owner)
                + "_" + serverPostNo + ".jpg";
        Path target = app.getFilesDir().toPath().resolve(relative);
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "receive_", ".tmp");
        try {
            LocationReceiveApi.fetchPhoto(token, serverPostNo, temp);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return dao.attachReceivedPhoto(owner, serverPostNo, post.getPhotoUri(), relative) > 0;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static final class Result {
        int saved;
        int photos;
        int photoFailures;
        int skipped;
    }
}
