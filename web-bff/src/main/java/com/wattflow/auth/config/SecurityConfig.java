package com.wattflow.auth.config;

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
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.client.RestClient;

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
            @Value("${KEYCLOAK_USER_INFO_URI:http://keycloak:8080/realms/wattflow/protocol/openid-connect/userinfo}") String userInfoUri) {
        ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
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

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, ClientRegistrationRepository registrations) throws Exception {
        CookieCsrfTokenRepository csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrf.setCookieName("XSRF-TOKEN");
        csrf.setHeaderName("X-CSRF-TOKEN");
        var csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName("_csrf");

        var logout = new OidcClientInitiatedLogoutSuccessHandler(registrations);
        logout.setPostLogoutRedirectUri("{baseUrl}/");

        http.csrf(c -> c.csrfTokenRepository(csrf).csrfTokenRequestHandler(csrfHandler))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health", "/actuator/info", "/api/v1/auth/login", "/api/v1/auth/signup", "/api/v1/auth/forgot-password", "/oauth2/**", "/login/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(o -> {})
                .logout(l -> l.logoutUrl("/api/v1/auth/logout").logoutSuccessHandler(logout)
                        .deleteCookies("wattflow_session", "XSRF-TOKEN").invalidateHttpSession(true));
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
