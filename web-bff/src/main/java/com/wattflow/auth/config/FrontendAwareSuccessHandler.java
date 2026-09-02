package com.wattflow.auth.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;

import java.io.IOException;

/**
 * OAuth2 login success handler that redirects the browser to the correct
 * frontend application at the path it requested.
 *
 * <p>Data source: {@link OAuth2AuthorizationRequest#getAttributes()} populated
 * by {@link RedirectAwareAuthorizationRequestResolver}. Spring Security stores
 * this object in the HTTP session for the duration of the OAuth2 round-trip
 * and {@link RetainingAuthorizationRequestRepository} retains it in the request scope
 * upon callback completion.
 */
public class FrontendAwareSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final AuthorizationRequestRepository<OAuth2AuthorizationRequest> authRequestRepo;
    private final String fallbackUrl;

    public FrontendAwareSuccessHandler(
            AuthorizationRequestRepository<OAuth2AuthorizationRequest> authRequestRepo,
            String fallbackUrl) {
        super(fallbackUrl);
        this.authRequestRepo = authRequestRepo;
        this.fallbackUrl = fallbackUrl;
        setAlwaysUseDefaultTargetUrl(false);
    }

    @Override
    protected String determineTargetUrl(HttpServletRequest request,
                                         HttpServletResponse response,
                                         Authentication authentication) {
        OAuth2AuthorizationRequest authRequest = authRequestRepo.loadAuthorizationRequest(request);

        if (authRequest != null) {
            String origin   = (String) authRequest.getAttribute(RedirectAwareAuthorizationRequestResolver.ATTR_ORIGIN);
            String redirect = (String) authRequest.getAttribute(RedirectAwareAuthorizationRequestResolver.ATTR_REDIRECT);

            if (origin != null && !origin.isBlank()) {
                String path = (redirect != null && !redirect.isBlank()) ? redirect : "/";
                return origin + path;
            }
        }
        return fallbackUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                         HttpServletResponse response,
                                         Authentication authentication) throws IOException {
        String targetUrl = determineTargetUrl(request, response, authentication);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
