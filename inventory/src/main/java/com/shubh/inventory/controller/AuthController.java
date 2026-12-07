package com.shubh.inventory.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/auth")
public class AuthController {

    public record CurrentUser(String username, List<String> roles) { }

    @GetMapping("/me")
    public CurrentUser me(Authentication authentication) {
        List<String> roles = new ArrayList<>();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            roles.add(authority.getAuthority().replace("ROLE_", ""));   // "ROLE_ADMIN" becomes "ADMIN"
        }
        return new CurrentUser(authentication.getName(), roles);
    }
}