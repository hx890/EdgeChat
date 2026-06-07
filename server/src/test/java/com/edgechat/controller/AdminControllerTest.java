package com.edgechat.controller;

import com.edgechat.dto.InviteItemDto;
import com.edgechat.service.AdminService;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminControllerTest {

    @Test
    void listRegisterLinksReturnsInvitesKeyUsedByAdminPage() {
        AdminService adminService = mock(AdminService.class);
        AdminController controller = new AdminController(adminService);
        InviteItemDto invite = new InviteItemDto();
        invite.setId(1L);
        invite.setToken("token");
        when(adminService.listRegisterLinks()).thenReturn(List.of(invite));

        ResponseEntity<Map<String, List<InviteItemDto>>> response = controller.listRegisterLinks();

        Map<String, List<InviteItemDto>> body = response.getBody();
        assertTrue(body.containsKey("invites"));
        assertFalse(body.containsKey("links"));
        assertEquals(invite, body.get("invites").get(0));
    }
}
