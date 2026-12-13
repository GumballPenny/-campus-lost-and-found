package com.example.lostfound.config;

import com.example.lostfound.domain.LostItem;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemKey;
import com.example.lostfound.domain.LostItem.LostItemRepository;
import com.example.lostfound.domain.LostItem.LostItemStatus;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class LostItemServiceTest {
    @Test
    void registerUsesMockedOutboundPort() {
        LostItemRepository repository = mock(LostItemRepository.class);
        LostItemService service = new LostItemService(repository);
        LostItemId id = LostItemId.newId();
        LostItemKey key = new LostItemKey("LF-1");

        service.register(id, key, "Phone");

        verify(repository).insert(new LostItem(id, key, LostItemStatus.REPORTED, "Phone"));
    }
}
