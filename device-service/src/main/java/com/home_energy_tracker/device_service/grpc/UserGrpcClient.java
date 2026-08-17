package com.home_energy_tracker.device_service.grpc;

import com.home_energy_tracker.grpc.UserExistsRequest;
import com.home_energy_tracker.grpc.UserExistsResponse;
import com.home_energy_tracker.grpc.UserGrpcServiceGrpc;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.stereotype.Component;

@Component
public class UserGrpcClient {

    private final UserGrpcServiceGrpc.UserGrpcServiceBlockingStub blockingStub;

    public UserGrpcClient(GrpcChannelFactory channels) {
        // Creates a channel using the configuration named 'user-service' in application.properties
        this.blockingStub = UserGrpcServiceGrpc.newBlockingStub(channels.createChannel("user-service"));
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
}
