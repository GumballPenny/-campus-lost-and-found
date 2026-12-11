package com.example.lostfound.domain;

public class InvalidLostItemTransition extends IllegalStateException {
    public InvalidLostItemTransition(String message) {
        super(message);
    }

    public InvalidLostItemTransition() {
        this("lost item cannot move to this status");
    }
}
