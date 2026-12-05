package com.billdesk.model;

public enum BusinessType {
    HOTEL("Hotel / Lodge"),
    RESTAURANT("Restaurant / Cafe"),
    GENERAL_STORE("General Store / Kirana"),
    SALON("Salon / Spa"),
    MEDICAL_SHOP("Medical Shop / Pharmacy"),
    OTHER("Other Business");

    private final String displayName;

    BusinessType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
