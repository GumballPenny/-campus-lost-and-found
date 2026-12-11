package com.example.lostfound.domain;

/** Required external verification before a reported item can be marked found. */
public interface FoundItemCheck {
    void verify(LostItemId id);
}
