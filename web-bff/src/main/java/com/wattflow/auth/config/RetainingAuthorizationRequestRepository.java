package com.wattflow.auth.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

/**
 * An {@link AuthorizationRequestRepository} that delegates to {@link HttpSessionOAuth2AuthorizationRequestRepository},
 * but retains the removed authorization request in the current {@link HttpServletRequest} attributes.
 *
 * This allows downstream components executing in the same request processing pipeline (such as
 * {@link FrontendAwareSuccessHandler}) to access the attributes that were captured before the OAuth2 flow began,
 * even after the session entry has been consumed and cleaned up to prevent replay attacks.
 */
public class RetainingAuthorizationRequestRepository implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    public static final String ATTR_SAVED_AUTH_REQUEST = "WATTFLOW_COMPLETED_AUTH_REQUEST";

    private final HttpSessionOAuth2AuthorizationRequestRepository delegate =
            new HttpSessionOAuth2AuthorizationRequestRepository();

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        OAuth2AuthorizationRequest current = (OAuth2AuthorizationRequest) request.getAttribute(ATTR_SAVED_AUTH_REQUEST);
        if (current != null) {
            return current;
        }
        return this.delegate.loadAuthorizationRequest(request);
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest,
                                         HttpServletRequest request,
                                         HttpServletResponse response) {
        this.delegate.saveAuthorizationRequest(authorizationRequest, request, response);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
                                                                  HttpServletResponse response) {
        OAuth2AuthorizationRequest authRequest = this.delegate.removeAuthorizationRequest(request, response);
        if (authRequest != null) {
            request.setAttribute(ATTR_SAVED_AUTH_REQUEST, authRequest);
        }
        return authRequest;
    }
}
