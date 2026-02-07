package com.example.coffee_shop.enums;

public enum DrinkType {
    COLD_BREW(1),
    ESPRESSO(2),
    AMERICANO(2),
    CAPPUCCINO(4),
    LATTE(4),
    MOCHA(6);

    private final int prepTimeMinutes;

    DrinkType(int prepTimeMinutes) {
        this.prepTimeMinutes = prepTimeMinutes;
    }

    public int getPrepTimeMinutes() {
        return prepTimeMinutes;
    }
}
