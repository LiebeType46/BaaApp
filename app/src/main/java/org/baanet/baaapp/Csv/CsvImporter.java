package org.baanet.baaapp.Csv;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import org.baanet.baaapp.common.CategoryLabelResolver;
import org.baanet.baaapp.common.MainCategory;
import org.baanet.baaapp.common.UserDataScope;
import org.baanet.baaapp.data.AppDatabase;
import org.baanet.baaapp.data.LocationEntity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

public class CsvImporter {
    private static final String TAG = "CsvImporter";
    private final AppDatabase db;

    public CsvImporter(AppDatabase db) {
        this.db = db;
    }

    public void importFromCsv(Context context, Uri fileUri) {
        try (Reader reader = new BufferedReader(new InputStreamReader(
                context.getContentResolver().openInputStream(fileUri), StandardCharsets.UTF_8))) {
            String owner = UserDataScope.getCurrentPublicId(context);
            List<LocationEntity> data = parse(reader, owner, value -> {
                MainCategory category = CategoryLabelResolver.fromLabel(context, value);
                return category == null ? value : category.getId();
            });
            db.locationDao().insertAll(data);
            Log.i(TAG, "CSV posts imported: " + data.size());
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "CSV import failed: " + e.getClass().getSimpleName());
        }
    }

    static List<LocationEntity> parse(Reader reader, String owner, UnaryOperator<String> categoryLabel)
            throws IOException {
        CsvRecordReader records = new CsvRecordReader(reader);
        List<LocationEntity> result = new ArrayList<>();
        for (List<String> fields; (fields = records.next()) != null; ) {
            int offset = fields.size() >= 7 && isPostNumber(fields.get(0).trim()) ? 1 : 0;
            if (fields.size() < offset + 6) continue;
            double latitude;
            double longitude;
            try {
                latitude = Double.parseDouble(fields.get(offset + 2).trim());
                longitude = Double.parseDouble(fields.get(offset + 3).trim());
            } catch (NumberFormatException e) {
                // A header or a record without numeric coordinates is not a post.
                continue;
            }
            String category = categoryLabel.apply(fields.get(offset).trim());
            String photo = fields.size() > offset + 6 ? fields.get(offset + 6).trim() : null;
            LocationEntity post = new LocationEntity(category, fields.get(offset + 1).trim(),
                    latitude, longitude, fields.get(offset + 4).trim(), fields.get(offset + 5), false, photo);
            post.setOwnerPublicId(owner);
            result.add(post);
        }
        return result;
    }

    private static boolean isPostNumber(String value) {
        try {
            Long.parseLong(value);
            return true;
        } catch (NumberFormatException e) {
            try {
                return UUID.fromString(value).toString().equalsIgnoreCase(value);
            } catch (IllegalArgumentException ignored) {
                return false;
            }
        }
    }
}
