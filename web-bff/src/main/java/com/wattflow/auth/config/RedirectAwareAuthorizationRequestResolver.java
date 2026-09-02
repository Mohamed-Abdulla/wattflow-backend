package com.wattflow.auth.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom OAuth2 authorization request resolver that captures the calling
 * frontend's origin and desired post-login redirect path, and stores them
 * inside {@link OAuth2AuthorizationRequest#getAttributes()}.
 */
public class RedirectAwareAuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {

    /** Attribute key: validated frontend origin stored inside OAuth2AuthorizationRequest */
    public static final String ATTR_ORIGIN   = "wattflow.login.origin";
    /** Attribute key: sanitized post-login relative path stored inside OAuth2AuthorizationRequest */
    public static final String ATTR_REDIRECT = "wattflow.login.redirect_after";

    private final DefaultOAuth2AuthorizationRequestResolver delegate;
    private final String defaultOrigin;
    private final List<String> allowedFrontendHosts;

    public RedirectAwareAuthorizationRequestResolver(
            ClientRegistrationRepository registrations,
            String defaultOrigin,
            List<String> allowedFrontendHosts) {
        this.delegate = new DefaultOAuth2AuthorizationRequestResolver(
                registrations, "/oauth2/authorization");
        this.defaultOrigin = defaultOrigin;
        this.allowedFrontendHosts = allowedFrontendHosts;
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
        OAuth2AuthorizationRequest base = delegate.resolve(request);
        return enrich(request, base);
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
        OAuth2AuthorizationRequest base = delegate.resolve(request, clientRegistrationId);
        return enrich(request, base);
    }

    private OAuth2AuthorizationRequest enrich(HttpServletRequest request, OAuth2AuthorizationRequest base) {
        if (base == null) return null;

        String origin = AuthUtils.resolveCallerOrigin(request, allowedFrontendHosts);
        if (origin == null) origin = defaultOrigin;

        String redirectAfter = AuthUtils.sanitizeRedirectPath(
                request.getParameter("redirect_after"));

        Map<String, Object> attrs = new HashMap<>(base.getAttributes());
        attrs.put(ATTR_ORIGIN,   origin);
        attrs.put(ATTR_REDIRECT, redirectAfter);

        return OAuth2AuthorizationRequest.from(base)
                .attributes(attrs)
                .build();
    }
}
