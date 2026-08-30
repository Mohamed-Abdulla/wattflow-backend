package com.wattflow.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/web")
public class WebProxyController {
    private final RestClient restClient;
    private final OAuth2AuthorizedClientManager clientManager;
    private final Map<String, String> downstreams;

    public WebProxyController(RestClient.Builder builder, OAuth2AuthorizedClientManager clientManager,
                              @Value("${app.downstream.user-service-url}") String user,
                              @Value("${app.downstream.device-service-url}") String device,
                              @Value("${app.downstream.usage-service-url}") String usage) {
        this.restClient = builder.build();
        this.clientManager = clientManager;
        this.downstreams = Map.of("user", user, "device", device, "usage", usage);
    }

    @RequestMapping(value = "/{service}/**", method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.PATCH})
    ResponseEntity<byte[]> proxy(@PathVariable String service, HttpServletRequest request,
                                 @RequestBody(required = false) byte[] body, Authentication authentication) {
        String base = downstreams.get(service);
        if (base == null) return ResponseEntity.notFound().build();
        String prefix = "/api/v1/web/" + service;
        String suffix = request.getRequestURI().substring(prefix.length());
        String target = UriComponentsBuilder.fromUriString(base + "/api/v1/" + service + suffix)
                .query(request.getQueryString()).build(true).toUriString();
        OAuth2AuthorizedClient client = clientManager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("keycloak").principal(authentication).build());
        if (client == null || client.getAccessToken() == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        HttpHeaders headers = new HttpHeaders();
        if (request.getContentType() != null) headers.setContentType(MediaType.parseMediaType(request.getContentType()));
        headers.setBearerAuth(client.getAccessToken().getTokenValue());
        headers.setAccept(MediaType.parseMediaTypes(request.getHeader("Accept") == null ? MediaType.ALL_VALUE : request.getHeader("Accept")));
        RestClient.RequestBodySpec call = restClient.method(HttpMethod.valueOf(request.getMethod())).uri(target).headers(h -> h.addAll(headers));
        RestClient.ResponseSpec response = body == null ? call.retrieve() : call.body(body).retrieve();
        return response.toEntity(byte[].class);
    }
}
