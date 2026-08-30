 package com.wattflow.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Value;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final String issuer;

    public AuthController(@Value("${KEYCLOAK_ISSUER_URI:http://localhost:8091/realms/wattflow}") String issuer) {
        this.issuer = issuer;
    }
    @GetMapping("/login")
    ResponseEntity<Void> login(HttpServletRequest request) {
        return ResponseEntity.status(302).header("Location", request.getContextPath() + "/oauth2/authorization/keycloak").build();
    }

    @GetMapping("/signup")
    ResponseEntity<Void> signup(HttpServletRequest request) {
        return ResponseEntity.status(302).header("Location", request.getContextPath() + "/oauth2/authorization/keycloak?prompt=create").build();
    }

    @GetMapping("/forgot-password")
    ResponseEntity<Void> forgotPassword() {
        return ResponseEntity.status(302).header("Location", issuer + "/protocol/openid-connect/forgot-credentials").build();
    }

    @GetMapping("/csrf")
    CsrfToken csrf(CsrfToken token) { return token; }

    @GetMapping("/me")
    ResponseEntity<Map<String, Object>> me(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof OidcUser user)) return ResponseEntity.ok(Map.of("subject", authentication.getName()));
        return ResponseEntity.ok(Map.of("subject", user.getSubject(), "email", user.getEmail() == null ? "" : user.getEmail(), "name", user.getFullName() == null ? "" : user.getFullName(), "claims", user.getClaims()));
    }
}
