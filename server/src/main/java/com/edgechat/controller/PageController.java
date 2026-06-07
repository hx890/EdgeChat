package com.edgechat.controller;

import com.edgechat.dto.SiteSettingsDto;
import com.edgechat.security.AuthUser;
import com.edgechat.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class PageController {

    private final UserService userService;

    private void addSiteAndUser(Model model, AuthUser authUser) {
        SiteSettingsDto site = userService.getSiteSettings();
        model.addAttribute("site", site);
        if (authUser != null) {
            model.addAttribute("user", authUser);
        } else {
            AuthUser empty = new AuthUser();
            empty.setUserId(null);
            empty.setUsername("");
            empty.setDisplayName("");
            empty.setAvatarUrl("");
            empty.setIsAdmin(false);
            empty.setSessionVersion(0);
            model.addAttribute("user", empty);
        }
    }

    @GetMapping("/login")
    public String loginPage(@AuthenticationPrincipal AuthUser authUser,
                            @RequestParam(required = false) String registered,
                            Model model) {
        addSiteAndUser(model, authUser);
        model.addAttribute("registered", "1".equals(registered));
        return "login";
    }

    @GetMapping("/register/{token}")
    public String registerPage(@AuthenticationPrincipal AuthUser authUser,
                               @PathVariable String token,
                               Model model) {
        addSiteAndUser(model, authUser);
        model.addAttribute("token", token);
        return "register";
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/chat";
    }

    @GetMapping("/chat")
    public String chatPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "chat";
    }

    @GetMapping("/settings")
    public String settingsPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "settings";
    }

    @GetMapping("/admin")
    public String adminPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "admin/index";
    }

    @GetMapping("/admin/users")
    public String adminUsersPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "admin/users";
    }

    @GetMapping("/admin/channels")
    public String adminChannelsPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "admin/channels";
    }

    @GetMapping("/admin/invites")
    public String adminInvitesPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "admin/invites";
    }

    @GetMapping("/admin/messages")
    public String adminMessagesPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "admin/messages";
    }

    @GetMapping("/admin/settings")
    public String adminSettingsPage(@AuthenticationPrincipal AuthUser authUser, Model model) {
        addSiteAndUser(model, authUser);
        return "admin/settings";
    }
}
