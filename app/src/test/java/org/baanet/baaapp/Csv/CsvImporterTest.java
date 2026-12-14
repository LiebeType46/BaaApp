package org.baanet.baaapp.Csv;

import org.baanet.baaapp.data.LocationEntity;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.Assert.*;

public class CsvImporterTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void readsExportedMultilineMemoAndAssignsNewPostNumber() throws Exception {
        String memo = "First, \"quoted\"\r\nSecond\nThird";
        LocationEntity original = new LocationEntity("DAILY", "Sub, category", 35, 139,
                "2026-12-14 09:00:00", memo, true, "photos/example.jpg");
        var csv = CsvExporter.export(List.of(original), folder.getRoot());
        try (var reader = Files.newBufferedReader(csv.toPath(), StandardCharsets.UTF_8)) {
            List<LocationEntity> posts = CsvImporter.parse(reader, "importer", UnaryOperator.identity());
            assertEquals(1, posts.size());
            LocationEntity post = posts.get(0);
            assertEquals(memo, post.getMemo());
            assertEquals("Sub, category", post.getSubCategory());
            assertEquals("photos/example.jpg", post.getPhotoUri());
            assertEquals("importer", post.getOwnerPublicId());
            assertNotEquals(original.getLocalPostNo(), post.getLocalPostNo());
            assertFalse(post.isUploadFlg());
        }
    }

    @Test
    public void readsLegacyAndNumberlessRecordsWithEmptyPhoto() throws IOException {
        String csv = "\uFEFFid,category,sub_category,latitude,longitude,timestamp,memo,photo_uri\r\n"
                + "7,DAILY,,35,139,2026/12/14 09:00:00,\"legacy, memo\",\r\n"
                + "INFO,,36,140,2026-12-14 10:00:00,";
        var posts = CsvImporter.parse(new StringReader(csv), null, UnaryOperator.identity());
        assertEquals(2, posts.size());
        assertEquals("legacy, memo", posts.get(0).getMemo());
        assertNull(posts.get(0).getPhotoUri());
        assertEquals("", posts.get(1).getMemo());
        assertEquals("INFO", posts.get(1).getCategory());
    }

    @Test
    public void rejectsUnclosedQuotes() {
        String csv = "DAILY,,35,139,2026-12-14 09:00:00,\"unfinished";
        assertThrows(IOException.class,
                () -> CsvImporter.parse(new StringReader(csv), null, UnaryOperator.identity()));
    }
}
