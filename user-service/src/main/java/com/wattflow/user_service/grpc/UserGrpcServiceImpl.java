package com.wattflow.user_service.grpc;

import com.wattflow.grpc.*;
import com.wattflow.user_service.service.UserService;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class UserGrpcServiceImpl extends UserGrpcServiceGrpc.UserGrpcServiceImplBase {

    private final UserService userService;

    public UserGrpcServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void userExists(UserExistsRequest request, StreamObserver<UserExistsResponse> responseObserver) {
        boolean exists = userService.existsById(request.getUserId());
        UserExistsResponse response = UserExistsResponse.newBuilder()
                .setExists(exists)
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    public void userIdForIdentity(UserIdentityRequest request, StreamObserver<UserIdentityResponse> responseObserver) {
        var id = userService.findIdByIdentitySubject(request.getIdentitySubject());
        UserIdentityResponse response = id.map(value -> UserIdentityResponse.newBuilder().setExists(true).setUserId(value).build())
                .orElseGet(() -> UserIdentityResponse.newBuilder().setExists(false).build());
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
