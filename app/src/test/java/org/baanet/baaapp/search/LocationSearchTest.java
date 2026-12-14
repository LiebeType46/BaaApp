package org.baanet.baaapp.search;

import org.baanet.baaapp.data.LocationEntity;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LocationSearchTest {
    @Test
    public void combinesCategoriesWithTextDatePhotoAndUploadFilters() {
        SearchCondition condition = new SearchCondition();
        condition.setCategory("INFO, SUPPORT");
        condition.setSubCategory("station");
        condition.setMemoKeyword("road");
        condition.setFromTimestamp("2026/12/14 09:00:00");
        condition.setToTimestamp("2026-12-14 10:00:00");
        condition.setHasPhoto(true);
        condition.setUploadFlg(false);

        LocationEntity first = post("INFO", "2026-12-14 10:00:00", "ROAD");
        LocationEntity second = post("SUPPORT", "2026/12/14 09:00:00", "road");
        LocationEntity noPhoto = post("INFO", first.getTimestamp(), "road");
        noPhoto.setPhotoUri(null);
        LocationEntity sent = post("INFO", first.getTimestamp(), "road");
        sent.setUploadFlg(true);
        LocationEntity wrongSubcategory = post("INFO", first.getTimestamp(), "road");
        wrongSubcategory.setSubCategory("Park");

        assertEquals(List.of(first, second), LocationSearch.filter(Arrays.asList(
                null, post("DAILY", first.getTimestamp(), "road"), first, noPhoto,
                sent, wrongSubcategory, post("INFO", first.getTimestamp(), "other"),
                post("INFO", "2026-12-14 10:00:01", "road"), second), condition, null));
    }

    @Test
    public void onlyMapAppliesRadiusAndIncludesBoundary() {
        SearchCondition condition = new SearchCondition();
        condition.setRadiusMeters(100.0);
        LocationEntity outside = post("INFO", null, "");
        LocationEntity boundary = post("INFO", null, "");
        List<LocationEntity> posts = List.of(outside, boundary);

        assertEquals(posts, LocationSearch.filter(posts, condition, null));
        assertEquals(List.of(boundary), LocationSearch.filter(posts, condition,
                post -> post == boundary ? 100 : 101));
    }

    @Test
    public void limitsMatchesInInputOrderAfterFiltering() {
        SearchCondition condition = new SearchCondition();
        condition.setCategory("INFO");
        condition.setResultLimit(1);
        LocationEntity first = post("INFO", null, "");
        assertEquals(List.of(first), LocationSearch.filter(
                List.of(post("DAILY", null, ""), first, post("INFO", null, "")), condition, null));
        assertTrue(LocationSearch.filter(null, condition, null).isEmpty());
    }

    private static LocationEntity post(String category, String timestamp, String memo) {
        return new LocationEntity(category, "Main Station", 35, 139, timestamp, memo,
                false, "photos/example.jpg");
    }
}
