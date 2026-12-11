package com.example.lostfound.domain;

public sealed interface LostItemStatus
        permits LostItemStatus.Reported, LostItemStatus.Found, LostItemStatus.Returned {
    LostItemStatus REPORTED = Reported.REPORTED;
    LostItemStatus FOUND = Found.FOUND;
    LostItemStatus RETURNED = Returned.RETURNED;

    String name();

    static LostItemStatus valueOf(String name) {
        return switch (name) {
            case "REPORTED" -> REPORTED;
            case "FOUND" -> FOUND;
            case "RETURNED" -> RETURNED;
            default -> throw new IllegalArgumentException("Unknown lost item status: " + name);
        };
    }

    enum Reported implements LostItemStatus { REPORTED }
    enum Found implements LostItemStatus { FOUND }
    enum Returned implements LostItemStatus { RETURNED }
}
