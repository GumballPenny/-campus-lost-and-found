package com.example.lostfound.config;

import com.example.lostfound.domain.LostItem.FoundItemCheck;
import com.example.lostfound.domain.LostItem.InvalidLostItemTransition;
import com.example.lostfound.domain.LostItem;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemKey;
import com.example.lostfound.domain.LostItem.LostItemStatus;
import com.example.lostfound.persistence.LostItemJpa;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@SpringBootTest
class ApplicationContextTest {
    @Autowired
    private FoundItemService service;

    @MockitoBean
    private LostItemJpa repository;

    @MockitoBean
    private FoundItemCheck check;

    @Test
    @WithMockUser(roles = "CUSTODIAN")
    void springInjectsRulesIntoService() {
        var id = LostItemId.newId();
        var returned = new LostItem(id, new LostItemKey("LF-RETURNED"), LostItemStatus.RETURNED, "Phone");
        when(repository.findByIdForUpdate(id)).thenReturn(Optional.of(returned));

        assertThrows(InvalidLostItemTransition.class, () -> service.markFound(id, "custodian"));
        verifyNoInteractions(check);
    }
}
