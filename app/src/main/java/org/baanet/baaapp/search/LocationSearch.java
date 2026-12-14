package org.baanet.baaapp.search;

import org.baanet.baaapp.common.PostTimestamp;
import org.baanet.baaapp.data.LocationEntity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;

public final class LocationSearch {
    private LocationSearch() { }

    /** A null distance function leaves radius filtering disabled. */
    public static List<LocationEntity> filter(List<LocationEntity> locations, SearchCondition condition,
                                              ToDoubleFunction<LocationEntity> distanceMeters) {
        List<LocationEntity> results = new ArrayList<>();
        if (locations == null) return results;

        List<String> categories = condition.getCategories();
        LocalDateTime from = PostTimestamp.parse(condition.getFromTimestamp());
        LocalDateTime to = PostTimestamp.parse(condition.getToTimestamp());
        Integer limit = condition.getResultLimit();
        Double radius = condition.getRadiusMeters();
        for (LocationEntity post : locations) {
            if (post == null || (!categories.isEmpty() && !categories.contains(post.getCategory()))
                    || !containsText(post.getSubCategory(), condition.getSubCategory())
                    || !PostTimestamp.isWithin(post.getTimestamp(), from, to)
                    || !containsText(post.getMemo(), condition.getMemoKeyword())
                    || (Boolean.TRUE.equals(condition.getHasPhoto()) && !hasPhoto(post))
                    || (condition.getUploadFlg() != null && condition.getUploadFlg() != post.isUploadFlg())) {
                continue;
            }
            if (distanceMeters != null && radius != null && distanceMeters.applyAsDouble(post) > radius) {
                continue;
            }
            results.add(post);
            if (limit != null && results.size() >= limit) break;
        }
        return results;
    }

    private static boolean containsText(String value, String keyword) {
        String normalizedKeyword = normalizeText(keyword);
        if (normalizedKeyword == null) return true;
        String normalizedValue = normalizeText(value);
        return normalizedValue != null && normalizedValue.toLowerCase(Locale.ROOT)
                .contains(normalizedKeyword.toLowerCase(Locale.ROOT));
    }

    private static boolean hasPhoto(LocationEntity post) {
        String path = normalizeText(post.getPhotoUri());
        return path != null && path.startsWith("photos/");
    }

    private static String normalizeText(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed) ? null : trimmed;
    }
}
