package com.wattflow.auth.config;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;

public final class AuthUtils {

    private AuthUtils() {}

    /**
     * Extracts scheme + host + port from a full URI string.
     * e.g. "http://localhost:3001/login/oauth2/code/keycloak" -> "http://localhost:3001"
     */
    public static String extractOriginFromUri(String uriString) {
        if (uriString == null || uriString.isBlank()) {
            return "http://localhost:3001";
        }
        try {
            URI uri = new URI(uriString);
            if (uri.getScheme() != null && uri.getHost() != null) {
                return uri.getScheme() + "://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
            }
            return "http://localhost:3001";
        } catch (Exception ignored) {
            return "http://localhost:3001";
        }
    }

    /**
     * Sanitizes candidate redirect path to prevent open redirect vulnerabilities.
     * Must be relative, non-empty, starting with a single '/' and not containing path traversal.
     */
    public static String sanitizeRedirectPath(String candidate) {
        if (candidate == null || candidate.isBlank()) return "/";
        if (!candidate.startsWith("/")) return "/";
        if (candidate.startsWith("//")) return "/";
        if (candidate.contains("..")) return "/";
        if (candidate.length() > 256) return "/";
        return candidate;
    }

    /**
     * Validates if the given candidate host:port is within the allowed list.
     */
    public static boolean isHostAllowed(String candidate, List<String> allowedHosts) {
        if (candidate == null || candidate.isBlank()) return false;
        try {
            URI uri = new URI(candidate);
            String hostPort = uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
            return allowedHosts.contains(hostPort);
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Resolves the caller origin from query parameter ("origin"), Referer, or Origin headers.
     * Always returns just the scheme://host[:port] origin (e.g. "http://localhost:3001").
     */
    public static String resolveCallerOrigin(HttpServletRequest request, List<String> allowedHosts) {
        String originParam = request.getParameter("origin");
        if (originParam != null && isHostAllowed(originParam, allowedHosts)) {
            try {
                URI uri = new URI(originParam);
                return uri.getScheme() + "://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
            } catch (Exception ignored) {}
        }
        for (String headerName : new String[]{"Referer", "Origin"}) {
            String value = request.getHeader(headerName);
            if (value == null || value.isBlank()) continue;
            try {
                URI uri = new URI(value);
                String hostPort = uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
                if (allowedHosts.contains(hostPort)) {
                    return uri.getScheme() + "://" + hostPort;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }
}
