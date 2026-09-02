package com.wattflow.auth.controller;

import com.wattflow.auth.config.AuthUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Value;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;

/**
 * Auth entry-points: login, logout, signup, forgot-password, me, csrf.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final String issuer;
    private final String defaultOrigin;
    private final List<String> allowedFrontendHosts;

    public AuthController(
            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8091/realms/wattflow}") String issuer,
            @Value("${app.oauth2.redirect-uri:${APP_OAUTH2_REDIRECT_URI:http://localhost:3001/login/oauth2/code/keycloak}}") String oauthRedirectUri,
            @Value("${app.allowed-frontend-hosts:${APP_ALLOWED_FRONTEND_HOSTS:localhost:3001,localhost:8000}}") String allowedHostsCsv) {
        this.issuer = issuer;
        this.allowedFrontendHosts = List.of(allowedHostsCsv.split(","));
        this.defaultOrigin = AuthUtils.extractOriginFromUri(oauthRedirectUri);
    }

    /**
     * Initiates the OAuth2 authorization code flow by redirecting to Spring Security's
     * OAuth2 authorization endpoint, preserving any desired redirect_after path or origin.
     */
    @GetMapping("/login")
    ResponseEntity<Void> login(
            HttpServletRequest request,
            @RequestParam(name = "redirect_after", required = false) String redirectAfter,
            @RequestParam(name = "origin", required = false) String origin) {

        StringBuilder target = new StringBuilder(request.getContextPath() + "/oauth2/authorization/keycloak");
        StringBuilder params = new StringBuilder();

        if (redirectAfter != null && !redirectAfter.isBlank()) {
            params.append("redirect_after=").append(URLEncoder.encode(redirectAfter, StandardCharsets.UTF_8));
        }

        if (origin != null && !origin.isBlank() && AuthUtils.isHostAllowed(origin, allowedFrontendHosts)) {
            if (!params.isEmpty()) params.append("&");
            params.append("origin=").append(URLEncoder.encode(origin, StandardCharsets.UTF_8));
        }

        if (!params.isEmpty()) {
            target.append("?").append(params);
        }

        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, target.toString())
                .build();
    }

    /**
     * GET logout — logs out the local Spring session, clears cookies on the browser,
     * and redirects the browser to Keycloak's OIDC end_session endpoint with an id_token_hint
     * to terminate the Keycloak SSO session silently without showing a prompt.
     *
     * After Keycloak finishes logout, it redirects the browser back to post_logout_redirect_uri
     * (the frontend root origin, e.g. http://localhost:3001/).
     */
    @GetMapping("/logout")
    ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        // 1. Extract id_token_hint before logging out session so Keycloak skips the confirmation prompt
        String idTokenHint = null;
        if (authentication != null && authentication.getPrincipal() instanceof OidcUser oidcUser) {
            if (oidcUser.getIdToken() != null) {
                idTokenHint = oidcUser.getIdToken().getTokenValue();
            }
        }

        // 2. Invalidate Spring Security context and HTTP session
        if (authentication != null) {
            new SecurityContextLogoutHandler().logout(request, response, authentication);
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        // 3. Clear session and CSRF cookies on the browser
        ResponseCookie sessionCookie = ResponseCookie.from("wattflow_session", "")
                .path("/")
                .maxAge(0)
                .httpOnly(true)
                .sameSite("Lax")
                .build();
        ResponseCookie xsrfCookie = ResponseCookie.from("XSRF-TOKEN", "")
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, sessionCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, xsrfCookie.toString());

        // 4. Resolve safe post-logout URI (frontend root, NEVER a protected path like /admin/dashboard)
        String postLogoutUri = resolvePostLogoutUri(request);

        // 5. Construct Keycloak logout URL with id_token_hint for non-interactive RP-initiated logout
        StringBuilder logoutUrl = new StringBuilder(issuer + "/protocol/openid-connect/logout");
        logoutUrl.append("?post_logout_redirect_uri=").append(URLEncoder.encode(postLogoutUri, StandardCharsets.UTF_8));
        logoutUrl.append("&client_id=web-bff");
        if (idTokenHint != null && !idTokenHint.isBlank()) {
            logoutUrl.append("&id_token_hint=").append(URLEncoder.encode(idTokenHint, StandardCharsets.UTF_8));
        }

        return ResponseEntity.status(302)
                .header(HttpHeaders.SET_COOKIE, sessionCookie.toString())
                .header(HttpHeaders.SET_COOKIE, xsrfCookie.toString())
                .header(HttpHeaders.LOCATION, logoutUrl.toString())
                .build();
    }

    @GetMapping("/signup")
    ResponseEntity<Void> signup(HttpServletRequest request) {
        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, request.getContextPath() + "/oauth2/authorization/keycloak?prompt=create")
                .build();
    }

    @GetMapping("/forgot-password")
    ResponseEntity<Void> forgotPassword() {
        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, issuer + "/protocol/openid-connect/forgot-credentials")
                .build();
    }

    @GetMapping("/csrf")
    CsrfToken csrf(CsrfToken token) { return token; }

    @GetMapping("/me")
    ResponseEntity<Map<String, Object>> me(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof OidcUser user))
            return ResponseEntity.ok(Map.of("subject", authentication.getName()));
        return ResponseEntity.ok(Map.of(
                "subject", user.getSubject(),
                "email",   user.getEmail()    == null ? "" : user.getEmail(),
                "name",    user.getFullName() == null ? "" : user.getFullName(),
                "claims",  user.getClaims()));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Resolves the post-logout redirect URI. Always directs to the frontend root
     * (e.g. "http://localhost:3001/"), never to a protected admin path.
     */
    private String resolvePostLogoutUri(HttpServletRequest request) {
        String origin = AuthUtils.resolveCallerOrigin(request, allowedFrontendHosts);
        if (origin == null) {
            origin = defaultOrigin;
        }
        return origin + "/";
    }
}
