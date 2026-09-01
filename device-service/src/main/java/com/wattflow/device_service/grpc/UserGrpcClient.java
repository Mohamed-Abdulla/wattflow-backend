package com.wattflow.device_service.grpc;

import com.wattflow.grpc.UserExistsRequest;
import com.wattflow.grpc.UserExistsResponse;
import com.wattflow.grpc.UserGrpcServiceGrpc;
import com.wattflow.grpc.UserIdentityRequest;
import io.grpc.ClientInterceptors;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.grpc.client.interceptor.security.BearerTokenAuthenticationInterceptor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class UserGrpcClient {

    private final UserGrpcServiceGrpc.UserGrpcServiceBlockingStub blockingStub;

    public UserGrpcClient(GrpcChannelFactory channels) {
        // Propagate the caller's validated Keycloak bearer token to the internal gRPC hop.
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
        if (userId == null || userId <= 0) {
            return false;
        }
        try {
            UserExistsRequest request = UserExistsRequest.newBuilder()
                    .setUserId(userId)
                    .build();
            UserExistsResponse response = blockingStub
                    .withDeadlineAfter(3, TimeUnit.SECONDS)
                    .userExists(request);
            return response.getExists();
        } catch (StatusRuntimeException e) {
            log.error("gRPC status error verifying user ID '{}': status={}", userId, e.getStatus(), e);
            return false;
        } catch (Exception e) {
            log.error("Unexpected gRPC failure verifying user ID '{}'", userId, e);
            return false;
        }
    }

    public Long findUserIdByIdentitySubject(String subject) {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        try {
            var response = blockingStub
                    .withDeadlineAfter(3, TimeUnit.SECONDS)
                    .userIdForIdentity(UserIdentityRequest.newBuilder().setIdentitySubject(subject).build());
            return response.getExists() ? response.getUserId() : null;
        } catch (StatusRuntimeException e) {
            log.error("gRPC status error resolving user for identity subject '{}': status={}", subject, e.getStatus(), e);
            return null;
        } catch (Exception e) {
            log.error("Unexpected gRPC failure resolving user for identity subject '{}'", subject, e);
            return null;
        }
    }
}
