package com.avertox.cases.model;

import java.util.Locale;

public enum Rarity {
    COMMON("&fCommon"),
    RARE("&9Rare"),
    EPIC("&5Epic"),
    LEGENDARY("&6Legendary");

    private final String coloredName;

    Rarity(String coloredName) {
        this.coloredName = coloredName;
    }

    public String getColoredName() {
        return coloredName;
    }

    public static Rarity fromString(String value) {
        if (value == null || value.isBlank()) {
            return COMMON;
        }
        try {
            return Rarity.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return COMMON;
        }
    }
}
