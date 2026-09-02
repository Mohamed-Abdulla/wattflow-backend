package com.wattflow.auth.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.ForwardedHeaderFilter;
import org.springframework.web.client.RestClient;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${KEYCLOAK_CLIENT_ID:web-bff}") String clientId,
            @Value("${KEYCLOAK_CLIENT_SECRET:}") String clientSecret,
            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8091/realms/wattflow}") String issuerUri,
            @Value("${KEYCLOAK_AUTHORIZATION_URI:http://localhost:8091/realms/wattflow/protocol/openid-connect/auth}") String authorizationUri,
            @Value("${KEYCLOAK_TOKEN_URI:http://keycloak:8080/realms/wattflow/protocol/openid-connect/token}") String tokenUri,
            @Value("${KEYCLOAK_JWK_SET_URI:http://keycloak:8080/realms/wattflow/protocol/openid-connect/certs}") String jwkSetUri,
            @Value("${KEYCLOAK_USER_INFO_URI:http://keycloak:8080/realms/wattflow/protocol/openid-connect/userinfo}") String userInfoUri,
            @Value("${app.oauth2.redirect-uri:${APP_OAUTH2_REDIRECT_URI:http://localhost:3001/login/oauth2/code/keycloak}}") String redirectUri) {
        ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(redirectUri)
                .authorizationUri(authorizationUri)
                .tokenUri(tokenUri)
                .jwkSetUri(jwkSetUri)
                .userInfoUri(userInfoUri)
                .userNameAttributeName("sub")
                .issuerUri(issuerUri)
                .scope("openid", "profile", "email")
                .clientName("Keycloak")
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }

    @Bean
    RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    /**
     * Register ForwardedHeaderFilter at order 0 so X-Forwarded-* headers from Kong
     * are applied before Spring Security sees the request. This lets Spring
     * reconstruct the correct public-facing Host/scheme for redirect URIs.
     */
    @Bean
    FilterRegistrationBean<ForwardedHeaderFilter> forwardedHeaderFilter() {
        var filter = new FilterRegistrationBean<>(new ForwardedHeaderFilter());
        filter.setOrder(0);
        return filter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ClientRegistrationRepository registrations,
            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8091/realms/wattflow}") String issuerUri,
            @Value("${app.oauth2.redirect-uri:${APP_OAUTH2_REDIRECT_URI:http://localhost:3001/login/oauth2/code/keycloak}}") String oauthRedirectUri,
            @Value("${app.allowed-frontend-hosts:${APP_ALLOWED_FRONTEND_HOSTS:localhost:3001,localhost:8000}}") String allowedHostsCsv) throws Exception {

        // Derive the default frontend origin from APP_OAUTH2_REDIRECT_URI.
        // OAuth2 cannot work if this value is wrong, so it's always a valid frontend URL.
        String frontendOrigin = AuthUtils.extractOriginFromUri(oauthRedirectUri);
        List<String> allowedHosts = List.of(allowedHostsCsv.split(","));

        CookieCsrfTokenRepository csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrf.setCookieName("XSRF-TOKEN");
        csrf.setHeaderName("X-CSRF-TOKEN");
        var csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName("_csrf");

        // Post-logout: send browser back to the frontend root.
        var logoutSuccessHandler = new OidcClientInitiatedLogoutSuccessHandler(registrations);
        logoutSuccessHandler.setPostLogoutRedirectUri(frontendOrigin + "/");

        // Shared repository that retains authorization requests across the callback phase
        var authRequestRepo = new RetainingAuthorizationRequestRepository();

        // Success: read {origin, redirect_after} from OAuth2AuthorizationRequest.attributes()
        // populated by RedirectAwareAuthorizationRequestResolver — never raw session attrs.
        var successHandler = new FrontendAwareSuccessHandler(authRequestRepo, frontendOrigin + "/");

        // Failure: back to frontend root with ?error for the frontend to handle.
        var failureHandler = new SimpleUrlAuthenticationFailureHandler(frontendOrigin + "/?error=login_failed");

        // Custom resolver: intercepts /oauth2/authorization/keycloak?redirect_after=...
        // and embeds origin + redirect_after into OAuth2AuthorizationRequest.attributes().
        var authRequestResolver = new RedirectAwareAuthorizationRequestResolver(
                registrations, frontendOrigin, allowedHosts);

        http.csrf(c -> c.csrfTokenRepository(csrf).csrfTokenRequestHandler(csrfHandler))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/api/v1/auth/login",
                                "/api/v1/auth/signup",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/logout",
                                "/oauth2/**",
                                "/login/**"
                        ).permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(o -> o
                        .authorizationEndpoint(a -> a
                                .authorizationRequestResolver(authRequestResolver)
                                .authorizationRequestRepository(authRequestRepo))
                        .successHandler(successHandler)
                        .failureHandler(failureHandler))
                .logout(l -> l
                        .logoutUrl("/api/v1/auth/logout")
                        .logoutSuccessHandler(logoutSuccessHandler)
                        .deleteCookies("wattflow_session", "XSRF-TOKEN")
                        .invalidateHttpSession(true));
        return http.build();
    }

    @Bean
    OAuth2AuthorizedClientManager authorizedClientManager(ClientRegistrationRepository registrations,
                                                           OAuth2AuthorizedClientRepository clients) {
        var manager = new DefaultOAuth2AuthorizedClientManager(registrations, clients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .authorizationCode().refreshToken().build());
        return manager;
    }
}
