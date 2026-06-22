package com.ai.gateway.domain.model;

import java.util.Arrays;

public enum CurrencyCode {
    CNY("CNY", "RMB"),
    USD("USD", "USD");

    private static final CurrencyCode DEFAULT = CNY;

    private final String code;
    private final String currencyName;

    CurrencyCode(String code, String currencyName) {
        this.code = code;
        this.currencyName = currencyName;
    }

    public String code() {
        return code;
    }

    public String currencyName() {
        return currencyName;
    }

    public static String defaultCode() {
        return DEFAULT.code;
    }

    public static String defaultCurrencyName() {
        return DEFAULT.currencyName;
    }

    public static CurrencyCode fromCode(String code) {
        String normalized = normalizeCode(code);
        return Arrays.stream(values())
                .filter(item -> item.code.equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported currency code: " + code));
    }

    public static String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            return DEFAULT.code;
        }
        return code.trim().toUpperCase();
    }
}
