package com.ee5805.oracle.model;

public enum ResponseLanguage {
    ZH_CN("zh-CN"), EN("en"), JA("ja");

    private final String code;
    ResponseLanguage(String code) { this.code = code; }
    public String getCode() { return code; }

    public static ResponseLanguage fromCode(String code) {
        for (ResponseLanguage language : values()) {
            if (language.code.equalsIgnoreCase(code)) return language;
        }
        throw new IllegalArgumentException("Unsupported response language: " + code);
    }
}
