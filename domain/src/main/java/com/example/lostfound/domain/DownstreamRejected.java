package com.example.lostfound.domain;

public class DownstreamRejected extends RuntimeException {
    public DownstreamRejected(String message) {
        super(message);
    }
}
