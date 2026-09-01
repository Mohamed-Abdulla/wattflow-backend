package com.wattflow.device_service.grpc;

import com.wattflow.grpc.UserExistsRequest;
import com.wattflow.grpc.UserExistsResponse;
import com.wattflow.grpc.UserGrpcServiceGrpc;
import com.wattflow.grpc.UserIdentityRequest;
import io.grpc.ClientInterceptors;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.grpc.client.interceptor.security.BearerTokenAuthenticationInterceptor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class UserGrpcClient {

    private final UserGrpcServiceGrpc.UserGrpcServiceBlockingStub blockingStub;

    public UserGrpcClient(GrpcChannelFactory channels) {
        // Propagate the caller's validated Keycloak bearer token to the internal gRPC hop.
        // The user-service gRPC security layer validates it independently; the network path
        // is not treated as an authorization boundary by itself.
        var channel = ClientInterceptors.intercept(
                channels.createChannel("user-service"),
                new BearerTokenAuthenticationInterceptor(UserGrpcClient::currentBearerToken));
        this.blockingStub = UserGrpcServiceGrpc.newBlockingStub(channel);
    }

    private static String currentBearerToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication instanceof JwtAuthenticationToken jwt ? jwt.getToken().getTokenValue() : "";
    }

    public boolean verifyUserExists(Long userId) {
        if (userId == null) {
            return false;
        }
        try {
            UserExistsRequest request = UserExistsRequest.newBuilder()
                    .setUserId(userId)
                    .build();
            UserExistsResponse response = blockingStub.userExists(request);
            return response.getExists();
        } catch (Exception e) {
            System.err.println("❌ gRPC call failed to verify user ID '" + userId + "': " + e.getMessage());
            return false;
        }
    }

    public Long findUserIdByIdentitySubject(String subject) {
        if (subject == null || subject.isBlank()) return null;
        try {
            var response = blockingStub.userIdForIdentity(UserIdentityRequest.newBuilder().setIdentitySubject(subject).build());
            return response.getExists() ? response.getUserId() : null;
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
