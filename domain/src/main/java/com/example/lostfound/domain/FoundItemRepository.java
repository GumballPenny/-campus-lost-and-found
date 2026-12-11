package com.example.lostfound.domain;

import java.util.Optional;

public interface FoundItemRepository {
    Optional<LostItem> findByIdForUpdate(LostItemId id);

    boolean changeStatus(LostItemId id, LostItemStatus from, LostItemStatus to, String actor);
}
