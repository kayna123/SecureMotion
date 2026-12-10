package com.smartcar.model;

/**
 * Enumeration representing transmission gear types.
 * Complements existing Gear enum for advanced safety modules.
 */
public enum GearType {
    PARK("P", "Park"),
    REVERSE("R", "Reverse"),
    NEUTRAL("N", "Neutral"),
    DRIVE("D", "Drive");

    private final String code;
    private final String label;

    GearType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return this.code;
    }

    public String getLabel() {
        return this.label;
    }

    public static GearType fromGear(Gear gear) {
        if (gear == null) {
            return PARK;
        }
        return GearType.valueOf(gear.name());
    }
}
