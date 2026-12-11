package com.example.lostfound.domain;

import java.util.Optional;

public interface LostItemRepository {
    void insert(LostItem item);

    int count(LostItemKey key);

    Optional<LostItem> findById(LostItemId id);
}
