package com.example.lostfound.config;

import com.example.lostfound.domain.LostItem.DuplicateLostItem;
import com.example.lostfound.domain.LostItem;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemKey;
import com.example.lostfound.domain.LostItem.LostItemNotFound;
import com.example.lostfound.domain.LostItem.LostItemRepository;
import com.example.lostfound.domain.LostItem.LostItemStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LostItemService {
    private final LostItemRepository repository;

    public LostItemService(LostItemRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public LostItem register(LostItemId id, LostItemKey key, String title) {
        var item = new LostItem(id, key, LostItemStatus.REPORTED, title);
        try {
            repository.insert(item);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateLostItem(key.value());
        }
        return item;
    }
    @Transactional(readOnly = true)
    public LostItem find(LostItemId id) {
        return repository.findById(id).orElseThrow(() -> new LostItemNotFound(id.value().toString()));
    }
}
