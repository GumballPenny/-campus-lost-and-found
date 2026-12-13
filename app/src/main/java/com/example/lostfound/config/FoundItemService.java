package com.example.lostfound.config;

import com.example.lostfound.domain.LostItem.FoundItemCheck;
import com.example.lostfound.domain.LostItem.FoundItemRepository;
import com.example.lostfound.domain.LostItem.InvalidLostItemTransition;
import com.example.lostfound.domain.LostItem;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemNotFound;
import com.example.lostfound.domain.LostItem.LostItemRule;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.example.lostfound.domain.LostItem.LostItemStatus.FOUND;

@Service
public class FoundItemService {
    private final FoundItemRepository repository;
    private final LostItemRule rules;
    private final FoundItemCheck check;

    public FoundItemService(FoundItemRepository repository, LostItemRule rules, FoundItemCheck check) {
        this.repository = repository;
        this.rules = rules;
        this.check = check;
    }
    @PreAuthorize("hasRole('CUSTODIAN')")
    @Transactional
    public LostItem markFound(LostItemId id, String actor) {
        var item = repository.findByIdForUpdate(id).orElseThrow(() -> new LostItemNotFound(id.value().toString()));
        if (item.status() == FOUND) return item;
        rules.check(item.status(), FOUND);
        check.verify(id);
        if (!repository.changeStatus(id, item.status(), FOUND, actor)) throw new InvalidLostItemTransition();
        return new LostItem(id, item.key(), FOUND, item.title());
    }
}
