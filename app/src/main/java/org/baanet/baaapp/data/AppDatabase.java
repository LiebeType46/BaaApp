package org.baanet.baaapp.data;

import android.content.Context;
import android.database.Cursor;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import org.baanet.baaapp.common.MainCategoryConverter;
import java.util.UUID;

@Database(entities = {LocationEntity.class, SearchConditionEntity.class}, version = 15, exportSchema = false)
@TypeConverters({MainCategoryConverter.class})
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;
    private static final String DB_NAME = "locations.db";

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DB_NAME
                            )
                            .setJournalMode(JournalMode.TRUNCATE)
                            .allowMainThreadQueries() // 必要に応じて非同期へ移行
                            .addMigrations(MIGRATION_2_3)
                            .addMigrations(MIGRATION_3_4)
                            .addMigrations(MIGRATION_4_5)
                            .addMigrations(MIGRATION_5_6)
                            .addMigrations(MIGRATION_6_7)
                            .addMigrations(MIGRATION_7_8)
                            .addMigrations(MIGRATION_8_9)
                            .addMigrations(MIGRATION_9_10)
                            .addMigrations(MIGRATION_10_11)
                            .addMigrations(MIGRATION_11_12)
                            .addMigrations(MIGRATION_12_13)
                            .addMigrations(MIGRATION_13_14)
                            .addMigrations(MIGRATION_14_15)
                            .build();
                    Log.d("AppDatabase", "AppDatabase initialized");
                }
            }
        }
        return instance;
    }

    public void checkpoint() {
        // The database is shared with login and sync, so an Activity must not close it.
        flushToDisk();
    }

    public void flushToDisk() {
        try {
            SupportSQLiteDatabase db =
                    getOpenHelper().getWritableDatabase();

            Cursor cursor = db.query("PRAGMA wal_checkpoint(FULL)");
            cursor.close();

            Log.d("AppDatabase", "WAL チェックポイントを実行しました。");
        } catch (Exception e) {
            Log.e("AppDatabase", "チェックポイント処理に失敗しました。", e);
        }
    }


    public abstract LocationDao locationDao();

    public abstract SearchConditionDao searchConditionDao();

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE locations ADD COLUMN category TEXT DEFAULT '日常'");
        }
    };

    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE locations ADD COLUMN subCategory TEXT");
        }
    };

    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            // 日本語 → enum名 へ変換
            database.execSQL(
                    "UPDATE locations SET category = 'DAILY' WHERE category IS NULL OR category = '日常'"
            );
            database.execSQL(
                    "UPDATE locations SET category = 'EMERGENCY' WHERE category = '緊急'"
            );
            database.execSQL(
                    "UPDATE locations SET category = 'WARNING' WHERE category = '警告'"
            );
            database.execSQL(
                    "UPDATE locations SET category = 'INFO' WHERE category = '情報'"
            );
            database.execSQL(
                    "UPDATE locations SET category = 'SUPPORT' WHERE category = '支援'"
            );
        }
    };

    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {

            // 1. 新テーブル作成（default を DAILY に）
            db.execSQL(
                    "CREATE TABLE locations_new (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "latitude REAL NOT NULL, " +
                            "longitude REAL NOT NULL, " +
                            "timestamp TEXT, " +
                            "memo TEXT, " +
                            "photoUri TEXT, " +
                            "category TEXT DEFAULT 'DAILY', " +
                            "subCategory TEXT" +
                            ")"
            );

            // 2. データコピー
            db.execSQL(
                    "INSERT INTO locations_new " +
                            "(id, latitude, longitude, timestamp, memo, photoUri, category, subCategory) " +
                            "SELECT id, latitude, longitude, timestamp, memo, photoUri, category, subCategory " +
                            "FROM locations"
            );

            // 3. 古いテーブル削除
            db.execSQL("DROP TABLE locations");

            // 4. リネーム
            db.execSQL("ALTER TABLE locations_new RENAME TO locations");
        }
    };

    static final  Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE locations ADD COLUMN uploadFlg INTEGER  NOT NULL DEFAULT 0");
        }
    };

    static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL(
                    "CREATE TABLE IF NOT EXISTS search_condition (" +
                            "id TEXT NOT NULL, " +
                            "category TEXT, " +
                            "subCategory TEXT, " +
                            "fromTimestamp TEXT, " +
                            "toTimestamp TEXT, " +
                            "memoKeyword TEXT, " +
                            "hasPhoto INTEGER, " +
                            "uploadFlg INTEGER, " +
                            "radiusMeters REAL, " +
                            "PRIMARY KEY(id)" +
                            ")"
            );
        }
    };

    static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE search_condition ADD COLUMN resultLimit INTEGER");
            db.execSQL(
                    "INSERT OR IGNORE INTO search_condition " +
                            "(id, category, subCategory, fromTimestamp, toTimestamp, memoKeyword, hasPhoto, uploadFlg, radiusMeters, resultLimit) " +
                            "VALUES ('default', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 50)"
            );
        }
    };

    static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL(
                    "UPDATE locations SET category = CASE " +
                            "WHEN category = 'EMERGENCY' OR category = '緊急' THEN 'EMERGENCY' " +
                            "WHEN category = 'WARNING' OR category = '警告' THEN 'WARNING' " +
                            "WHEN category = 'INFO' OR category = '情報' THEN 'INFO' " +
                            "WHEN category = 'SUPPORT' OR category = '支援' THEN 'SUPPORT' " +
                            "WHEN category = 'DAILY' OR category = '日常' THEN 'DAILY' " +
                            "ELSE 'DAILY' END"
            );

            db.execSQL(
                    "UPDATE search_condition SET category = " +
                            "replace(replace(replace(replace(replace(category, " +
                            "'緊急', 'EMERGENCY'), " +
                            "'警告', 'WARNING'), " +
                            "'情報', 'INFO'), " +
                            "'支援', 'SUPPORT'), " +
                            "'日常', 'DAILY') " +
                            "WHERE category IS NOT NULL"
            );
        }
    };

    static final Migration MIGRATION_10_11 = new Migration(10, 11) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL(
                    "UPDATE locations SET photoUri = " +
                            "substr(photoUri, instr(photoUri, 'photos/')) " +
                            "WHERE photoUri IS NOT NULL " +
                            "AND photoUri != '' " +
                            "AND instr(photoUri, 'photos/') > 0"
            );
        }
    };

    static final Migration MIGRATION_11_12 = new Migration(11, 12) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE locations ADD COLUMN ownerPublicId TEXT");
            db.execSQL("ALTER TABLE search_condition ADD COLUMN ownerPublicId TEXT");
        }
    };

    static final Migration MIGRATION_12_13 = new Migration(12, 13) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE locations ADD COLUMN serverLocationId INTEGER");
            db.execSQL("ALTER TABLE locations ADD COLUMN photoUploadFlg INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE locations ADD COLUMN photoUploadRetryCount INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE locations ADD COLUMN lastPhotoUploadError TEXT");
        }
    };

    static final Migration MIGRATION_13_14 = new Migration(13, 14) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL(
                    "UPDATE locations SET photoUri = NULL " +
                            "WHERE photoUri IS NOT NULL " +
                            "AND (trim(photoUri) = '' OR lower(trim(photoUri)) = 'null')"
            );
        }
    };

    public static final Migration MIGRATION_14_15 = new Migration(14, 15) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE locations_uuid (localPostNo TEXT NOT NULL PRIMARY KEY, "
                    + "legacyLocalPostNo INTEGER, postNoSynced INTEGER NOT NULL, category TEXT, "
                    + "subCategory TEXT, latitude REAL NOT NULL, longitude REAL NOT NULL, timestamp TEXT, "
                    + "memo TEXT, uploadFlg INTEGER NOT NULL, ownerPublicId TEXT, serverPostNo INTEGER, "
                    + "photoUploadFlg INTEGER NOT NULL, photoUploadRetryCount INTEGER NOT NULL, "
                    + "lastPhotoUploadError TEXT, photoUri TEXT)");
            // Room wraps migrations in a transaction: the UUID mapping is committed with the data.
            try (Cursor rows = db.query("SELECT id FROM locations ORDER BY id")) {
                while (rows.moveToNext()) {
                    db.execSQL("INSERT INTO locations_uuid SELECT ?, id, 0, category, subCategory, "
                                    + "latitude, longitude, timestamp, memo, uploadFlg, ownerPublicId, "
                                    + "serverLocationId, photoUploadFlg, photoUploadRetryCount, "
                                    + "lastPhotoUploadError, photoUri FROM locations WHERE id = ?",
                            new Object[]{UUID.randomUUID().toString(), rows.getInt(0)});
                }
            }
            db.execSQL("DROP TABLE locations");
            db.execSQL("ALTER TABLE locations_uuid RENAME TO locations");
            Log.i("BaaMigration", "Local post UUID migration completed; legacy numbers retained");
        }
    };
}
