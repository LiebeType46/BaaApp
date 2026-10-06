package org.baanet.baaapp.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.UUID;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class PostNumberMigrationTest {
    @Test
    public void migrationPreservesPostsPhotosOwnersAndSearchAndSurvivesReopen() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String name = "post-number-migration-test-" + UUID.randomUUID() + ".db";
        try {
            try (SQLiteDatabase old = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)) {
                old.execSQL("CREATE TABLE locations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                        + "category TEXT, subCategory TEXT, latitude REAL NOT NULL, longitude REAL NOT NULL, "
                        + "timestamp TEXT, memo TEXT, uploadFlg INTEGER NOT NULL, photoUri TEXT, "
                        + "ownerPublicId TEXT, serverLocationId INTEGER, photoUploadFlg INTEGER NOT NULL, "
                        + "photoUploadRetryCount INTEGER NOT NULL, lastPhotoUploadError TEXT)");
                old.execSQL("CREATE TABLE search_condition (id TEXT NOT NULL PRIMARY KEY, category TEXT, "
                        + "subCategory TEXT, fromTimestamp TEXT, toTimestamp TEXT, memoKeyword TEXT, "
                        + "hasPhoto INTEGER, uploadFlg INTEGER, radiusMeters REAL, resultLimit INTEGER, ownerPublicId TEXT)");
                old.execSQL("INSERT INTO locations VALUES (7, 'DAILY', 'sub', 35, 139, '2026/10/06 12:00:00', "
                        + "'memo', 1, 'photos/retained.jpg', 'owner-A', 88, 1, 2, 'retained error')");
                old.execSQL("INSERT INTO locations VALUES (8, 'INFO', NULL, 36, 140, NULL, NULL, "
                        + "0, NULL, NULL, NULL, 0, 0, NULL)");
                old.execSQL("INSERT INTO search_condition (id, resultLimit, ownerPublicId) VALUES ('owner-A:current', 50, 'owner-A')");
                old.setVersion(14);
            }
            String uuid;
            AppDatabase upgraded = open(context, name);
            try {
                LocationEntity post = upgraded.locationDao().getAllLocationsLatestFirstByOwner("owner-A").get(0);
                uuid = post.getLocalPostNo();
                assertEquals(uuid, UUID.fromString(uuid).toString());
                assertEquals(Integer.valueOf(7), post.getLegacyLocalPostNo());
                assertEquals(Long.valueOf(88), post.getServerPostNo());
                assertTrue(post.isUploadFlg());
                assertFalse(post.isPostNoSynced());
                assertTrue(post.isPhotoUploadFlg());
                assertEquals(2, post.getPhotoUploadRetryCount());
                assertEquals("retained error", post.getLastPhotoUploadError());
                assertEquals("photos/retained.jpg", post.getPhotoUri());
                assertEquals("memo", post.getMemo());
                assertEquals(1, upgraded.locationDao().getAllUnownedLocationsLatestFirst().size());
                assertEquals(1, upgraded.locationDao().getLocationsNeedingServerSyncByOwner("owner-A").size());
                try (var cursor = upgraded.getOpenHelper().getReadableDatabase().query("SELECT resultLimit FROM search_condition")) {
                    assertTrue(cursor.moveToFirst());
                    assertEquals(50, cursor.getInt(0));
                }
                String canonical = UUID.randomUUID().toString();
                assertEquals(1, upgraded.locationDao().confirmPostNo(uuid, canonical, 88, "owner-A"));
                assertEquals(0, upgraded.locationDao().getLocationsNeedingServerSyncByOwner("owner-A").size());
                assertNull(upgraded.locationDao().findByPostNoAndOwner(uuid, "owner-A"));
                uuid = canonical;
            } finally { upgraded.close(); }
            AppDatabase reopened = open(context, name);
            try {
                LocationEntity post = reopened.locationDao().findByPostNoAndOwner(uuid, "owner-A");
                assertNotNull(post);
                assertTrue(post.isPostNoSynced());
                assertEquals("photos/retained.jpg", post.getPhotoUri());
            } finally { reopened.close(); }
        } finally {
            context.deleteDatabase(name);
        }
    }

    private AppDatabase open(Context context, String name) {
        return Room.databaseBuilder(context, AppDatabase.class, name)
                .addMigrations(AppDatabase.MIGRATION_14_15).allowMainThreadQueries().build();
    }
}
