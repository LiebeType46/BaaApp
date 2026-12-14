package org.baanet.baaapp.common;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AppLanguageTest {
    @Test
    public void savedCodeResolvesToTheSameLanguage() {
        for (AppLanguage language : AppLanguage.values()) {
            assertEquals(language, AppLanguage.fromCode(language.code()));
        }
    }

    @Test
    public void missingAndUnsupportedCodesFallBackToJapanese() {
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromCode(null));
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromCode(""));
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromCode("unsupported"));
    }
}
