package com.wattflow.user_service.grpc;

import com.wattflow.grpc.*;
import com.wattflow.user_service.service.UserService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.grpc.server.service.GrpcService;

@Slf4j
@GrpcService
public class UserGrpcServiceImpl extends UserGrpcServiceGrpc.UserGrpcServiceImplBase {

    private final UserService userService;

    public UserGrpcServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void userExists(UserExistsRequest request, StreamObserver<UserExistsResponse> responseObserver) {
        long userId = request.getUserId();
        if (userId <= 0) {
            log.warn("gRPC userExists received invalid userId: {}", userId);
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription("Invalid user ID").asRuntimeException());
            return;
        }

        try {
            boolean exists = userService.existsById(userId);
            UserExistsResponse response = UserExistsResponse.newBuilder()
                    .setExists(exists)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("Unhandled error processing gRPC userExists for userId {}", userId, e);
            responseObserver.onError(Status.INTERNAL.withDescription("Internal server error").asRuntimeException());
        }
    }

    @Override
    public void userIdForIdentity(UserIdentityRequest request, StreamObserver<UserIdentityResponse> responseObserver) {
        String subject = request.getIdentitySubject();
        if (subject == null || subject.isBlank()) {
            log.warn("gRPC userIdForIdentity received empty identitySubject");
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription("Identity subject cannot be empty").asRuntimeException());
            return;
        }

        try {
            var id = userService.findIdByIdentitySubject(subject);
            UserIdentityResponse response = id
                    .map(value -> UserIdentityResponse.newBuilder().setExists(true).setUserId(value).build())
                    .orElseGet(() -> UserIdentityResponse.newBuilder().setExists(false).build());

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("Unhandled error processing gRPC userIdForIdentity for subject {}", subject, e);
            responseObserver.onError(Status.INTERNAL.withDescription("Internal server error").asRuntimeException());
        }
    }
}
