package org.baanet.baaapp.common;

public enum AppLanguage {
    JAPANESE("ja", "language_jp.properties", "settings.language_japanese"),
    ENGLISH("en", "language_en.properties", "settings.language_english");

    private final String code;
    private final String assetName;
    private final String labelKey;

    AppLanguage(String code, String assetName, String labelKey) {
        this.code = code;
        this.assetName = assetName;
        this.labelKey = labelKey;
    }

    String code() {
        return code;
    }

    String assetName() {
        return assetName;
    }

    public String labelKey() {
        return labelKey;
    }

    static AppLanguage fromCode(String code) {
        for (AppLanguage language : values()) {
            if (language.code.equals(code)) return language;
        }
        return JAPANESE;
    }
}
