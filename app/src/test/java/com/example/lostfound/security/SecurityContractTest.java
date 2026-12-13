package com.example.lostfound.security;

import com.example.lostfound.config.FoundItemService;
import org.springframework.security.authentication.AuthenticationManager;
import com.example.lostfound.config.LostItemService;
import com.example.lostfound.handler.*;
import com.example.lostfound.config.CorrelationFilter;
import com.example.lostfound.domain.LostItem;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemKey;
import com.example.lostfound.domain.LostItem.LostItemStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({LostItemController.class, AuthController.class})
@ContextConfiguration(classes = {LostItemController.class, AuthController.class,
        ApiExceptionHandler.class, RequestErrors.class})
@Import({CorrelationFilter.class,SecurityConfiguration.class,SecurityErrors.class})
class SecurityContractTest {
    @Autowired MockMvc mvc;
    @MockitoBean LostItemService service;
    @MockitoBean FoundItemService foundService;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean AuthenticationManager manager;
    @MockitoBean TokenService tokens;
    private final UUID id=UUID.randomUUID();

    @Test void anonymousCannotRead() throws Exception {
        mvc.perform(get("/api/v1/lost-items/"+id).header("X-Correlation-Id","anonymous-check"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("valid token required"))
                .andExpect(header().string("X-Correlation-Id", "anonymous-check"))
                .andExpect(jsonPath("$.correlationId").value("anonymous-check"));
        verifyNoInteractions(service, foundService);
    }
    @Test void juniorNeverCallsLockedService() throws Exception {
        mvc.perform(post("/api/v1/lost-items/"+id+"/found")
                        .header("X-Correlation-Id","junior-check")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FINDER"))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("not allowed for your role"))
                .andExpect(header().string("X-Correlation-Id", "junior-check"))
                .andExpect(jsonPath("$.correlationId").value("junior-check"));
        verifyNoInteractions(service, foundService);
    }
    @Test void seniorUsesTokenSubjectNotJsonActor() throws Exception {
        var item=new LostItem(new LostItemId(id),new LostItemKey("LF-SEC"),LostItemStatus.FOUND,"Phone");
        when(foundService.markFound(any(),eq("custodian"))).thenReturn(item);
        mvc.perform(post("/api/v1/lost-items/"+id+"/found")
                        .contentType("application/json").content("{\"actor\":\"attacker\",\"role\":\"CUSTODIAN\"}")
                        .with(jwt().jwt(j -> j.subject("custodian"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CUSTODIAN"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FOUND"));
        verify(foundService).markFound(new LostItemId(id),"custodian");
    }
    @Test void meUsesToken() throws Exception {
        mvc.perform(get("/api/me").with(jwt().jwt(j->j.subject("finder"))
                        .authorities(new SimpleGrantedAuthority("ROLE_FINDER"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("finder"))
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_FINDER"));
    }
    @Test void malformedBearerIs401() throws Exception {
        when(decoder.decode("broken")).thenThrow(new org.springframework.security.oauth2.jwt.BadJwtException("bad"));
        mvc.perform(get("/api/me").header("Authorization","Bearer broken"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.NullAndEmptySource
    @org.junit.jupiter.params.provider.ValueSource(strings = {"campus with space"})
    void missingOrInvalidIdIsGeneratedOnce(String supplied) throws Exception {
        var request = get("/api/v1/lost-items/{id}", id);
        if (supplied != null) {
            request.header("X-Correlation-Id", supplied);
        }
        var response = mvc.perform(request).andExpect(status().isUnauthorized())
                .andReturn().getResponse();
        String generated = response.getHeader("X-Correlation-Id");
        org.junit.jupiter.api.Assertions.assertEquals(generated, UUID.fromString(generated).toString());
        org.skyscreamer.jsonassert.JSONAssert.assertEquals(
                "{correlationId:'" + generated + "'}", response.getContentAsString(), false);
    }

    @Test void overlongIdIsReplacedOnValidationError() throws Exception {
        var response = mvc.perform(get("/api/v1/lost-items/not-a-uuid")
                        .header("X-Correlation-Id", "x".repeat(65))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FINDER"))))
                .andExpect(status().isBadRequest()).andReturn().getResponse();
        String generated = response.getHeader("X-Correlation-Id");
        org.junit.jupiter.api.Assertions.assertEquals(generated, UUID.fromString(generated).toString());
        org.skyscreamer.jsonassert.JSONAssert.assertEquals(
                "{correlationId:'" + generated + "'}", response.getContentAsString(), false);
    }
}
