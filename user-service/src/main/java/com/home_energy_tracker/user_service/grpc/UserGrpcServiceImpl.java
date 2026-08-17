package com.home_energy_tracker.user_service.grpc;

import com.home_energy_tracker.grpc.UserExistsRequest;
import com.home_energy_tracker.grpc.UserExistsResponse;
import com.home_energy_tracker.grpc.UserGrpcServiceGrpc;
import com.home_energy_tracker.user_service.service.UserService;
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
}
