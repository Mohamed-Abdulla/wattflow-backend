package com.home_energy_tracker.user_service.api;

import com.home_energy_tracker.user_service.dto.UserCreateRequest;
import com.home_energy_tracker.user_service.dto.UserResponse;
import com.home_energy_tracker.user_service.dto.UserUpdateRequest;
import com.home_energy_tracker.user_service.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;

@Tag(name = "User Management", description = "Endpoints for managing users in the Home Energy Tracker system")
public interface UserApi {

    @Operation(summary = "Create a new user", description = "Creates a new user with a unique email address")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User successfully created",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input or validation error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Email already exists",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    ResponseEntity<UserResponse> createUser(UserCreateRequest request);

    @Operation(summary = "Get user by ID", description = "Retrieves details of a user by their unique identifier")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User retrieved successfully",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    ResponseEntity<UserResponse> getUserById(
            @Parameter(description = "ID of the user to retrieve", required = true) Long id);

    @Operation(summary = "Get all users with pagination", description = "Retrieves a paginated list of users in the system")
    @ApiResponse(responseCode = "200", description = "Page of users retrieved successfully")
    ResponseEntity<Page<UserResponse>> getAllUsers(@ParameterObject Pageable pageable);

    @Operation(summary = "Update user details", description = "Updates details of an existing user")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User updated successfully",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input or validation error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Email collision detected",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    ResponseEntity<UserResponse> updateUser(
            @Parameter(description = "ID of the user to update", required = true) Long id,
            UserUpdateRequest request);

    @Operation(summary = "Delete a user", description = "Deletes a user from the system by their unique identifier")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User deleted successfully"),
            @ApiResponse(responseCode = "404", description = "User not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    ResponseEntity<Void> deleteUser(
            @Parameter(description = "ID of the user to delete", required = true) Long id);
}
