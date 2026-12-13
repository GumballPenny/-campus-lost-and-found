package com.example.lostfound.security;
import com.example.lostfound.config.FoundItemService;
import com.example.lostfound.domain.LostItem.FoundItemCheck;
import com.example.lostfound.domain.LostItem.FoundItemRepository;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemRule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
@SpringJUnitConfig(MethodSecurityTest.Config.class)
class MethodSecurityTest {
    @Configuration @EnableMethodSecurity(proxyTargetClass = true) @Import(FoundItemService.class) static class Config {}
    @Autowired FoundItemService service;
    @MockitoBean FoundItemRepository repository;
    @MockitoBean LostItemRule rules;
    @MockitoBean FoundItemCheck foundItemCheck;
    @Test @WithMockUser(roles="FINDER")
    void juniorCannotBypassController() {
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.markFound(LostItemId.newId(),"finder"));
        verifyNoInteractions(repository,rules,foundItemCheck);
    }
}
