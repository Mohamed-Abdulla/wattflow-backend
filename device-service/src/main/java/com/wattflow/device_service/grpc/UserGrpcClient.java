package com.wattflow.device_service.grpc;

import com.wattflow.grpc.UserExistsRequest;
import com.wattflow.grpc.UserExistsResponse;
import com.wattflow.grpc.UserGrpcServiceGrpc;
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
