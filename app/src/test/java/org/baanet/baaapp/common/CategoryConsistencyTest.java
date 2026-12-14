package org.baanet.baaapp.common;

import org.baanet.baaapp.data.LocationEntity;
import org.baanet.baaapp.search.LocationSearch;
import org.baanet.baaapp.search.SearchCondition;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import static org.junit.Assert.*;

public class CategoryConsistencyTest {
    @Test
    public void japaneseLabelsRoundTripThroughStorageAndSearch() throws IOException {
        Properties japanese = new Properties();
        try (var reader = Files.newBufferedReader(
                Path.of("src/main/assets/language_jp.properties"), StandardCharsets.UTF_8)) {
            japanese.load(reader);
        }
        for (MainCategory category : MainCategory.values()) {
            String label = CategoryLabelResolver.resolveLabel(category, japanese::getProperty);
            assertNotNull(label);
            assertNotEquals(category.getId(), label);
            assertEquals(category, CategoryLabelResolver.resolveCategory(label, japanese::getProperty));
            assertEquals(category, MainCategoryConverter.toCategory(label));

            LocationEntity post = new LocationEntity(label, null, 35, 139, null, null, false, null);
            assertEquals(category.getId(), post.getCategory());
            assertEquals(label, CategoryLabelResolver.resolveLabel(
                    MainCategoryConverter.toCategory(post.getCategory()), japanese::getProperty));

            SearchCondition condition = new SearchCondition();
            condition.setCategories(Arrays.asList(" " + label + " ", category.getId(), null, "unknown"));
            assertEquals(List.of(category.getId()), condition.getCategories());
            assertEquals(List.of(post), LocationSearch.filter(List.of(post), condition, null));
        }
    }

    @Test
    public void activeLanguageAndLegacyLabelsBothResolve() {
        assertEquals(MainCategory.INFO, CategoryLabelResolver.resolveCategory(
                "category.info translated", key -> key + " translated"));
        assertEquals(MainCategory.INFO, CategoryLabelResolver.resolveCategory(
                "\u60c5\u5831", key -> key + " translated"));
        assertEquals(MainCategory.INFO, CategoryLabelResolver.resolveCategory(
                " info ", key -> key + " translated"));
        assertNull(CategoryLabelResolver.resolveCategory("unknown", key -> key + " translated"));
    }
}
