package org.baanet.baaapp.common;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class LanguageAssetTest {
    @Test
    public void englishMatchesJapaneseKeysAndFormatArguments() throws IOException {
        Properties japanese = load(AppLanguage.JAPANESE);
        Properties english = load(AppLanguage.ENGLISH);
        assertEquals(japanese.stringPropertyNames(), english.stringPropertyNames());
        Pattern specifier = Pattern.compile("%[ds]");
        for (String key : japanese.stringPropertyNames()) {
            String translated = english.getProperty(key);
            assertFalse(key, translated.trim().isEmpty());
            assertEquals(key, specifier.matcher(japanese.getProperty(key)).results().map(m -> m.group())
                    .collect(Collectors.toList()),
                    specifier.matcher(translated).results().map(m -> m.group()).collect(Collectors.toList()));
        }
        assertEquals("Save", english.getProperty("common.register"));
        assertEquals("Create account", english.getProperty("register.button"));
        assertEquals("Location added: Emergency", english.getProperty("register.complete")
                + english.getProperty("category.emergency"));
        assertTrue(String.format(Locale.ENGLISH, english.getProperty("receive.complete"), 197, 11, 0, 0)
                .contains("Posts: 197"));
    }

    private static Properties load(AppLanguage language) throws IOException {
        Properties strings = new Properties();
        try (var reader = Files.newBufferedReader(Path.of("src/main/assets", language.assetName()),
                StandardCharsets.UTF_8)) {
            strings.load(reader);
        }
        return strings;
    }
}
