package com.home_energy_tracker.user_service.service;

import com.home_energy_tracker.user_service.dto.UserCreateRequest;
import com.home_energy_tracker.user_service.dto.UserResponse;
import com.home_energy_tracker.user_service.dto.UserUpdateRequest;
import com.home_energy_tracker.user_service.entity.User;
import com.home_energy_tracker.user_service.exception.EmailAlreadyExistsException;
import com.home_energy_tracker.user_service.exception.ResourceNotFoundException;
import com.home_energy_tracker.user_service.mapper.UserMapper;
import com.home_energy_tracker.user_service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Spy
    private UserMapper userMapper = new UserMapper();

    @InjectMocks
    private UserService userService;

    private User user;
    private UserCreateRequest createRequest;
    private UserUpdateRequest updateRequest;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .name("John")
                .surname("Doe")
                .email("john.doe@example.com")
                .address("123 Street")
                .alerting(true)
                .energyAlertingThreshold(150.0)
                .build();

        createRequest = UserCreateRequest.builder()
                .name("John")
                .surname("Doe")
                .email("john.doe@example.com")
                .address("123 Street")
                .alerting(true)
                .energyAlertingThreshold(150.0)
                .build();

        updateRequest = UserUpdateRequest.builder()
                .name("Johnny")
                .surname("Doe")
                .email("johnny.doe@example.com")
                .address("456 Avenue")
                .alerting(false)
                .energyAlertingThreshold(200.0)
                .build();
    }

    @Test
    void createUser_Success() {
        when(userRepository.existsByEmail(createRequest.email())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponse response = userService.createUser(createRequest);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo(createRequest.email());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUser_ThrowsEmailAlreadyExistsException() {
        when(userRepository.existsByEmail(createRequest.email())).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(createRequest))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void getUserById_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getUserById(1L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo(user.getEmail());
    }

    @Test
    void getUserById_ThrowsResourceNotFoundException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void getAllUsers_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> page = new PageImpl<>(Collections.singletonList(user));
        when(userRepository.findAll(pageable)).thenReturn(page);

        Page<UserResponse> responses = userService.getAllUsers(pageable);

        assertThat(responses).isNotEmpty();
        assertThat(responses.getContent().get(0).id()).isEqualTo(1L);
    }

    @Test
    void updateUser_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail(updateRequest.email())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserResponse response = userService.updateUser(1L, updateRequest);

        assertThat(response).isNotNull();
        assertThat(response.name()).isEqualTo(updateRequest.name());
        assertThat(response.email()).isEqualTo(updateRequest.email());
        verify(userRepository).save(user);
    }

    @Test
    void updateUser_EmailConflict_ThrowsEmailAlreadyExistsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail(updateRequest.email())).thenReturn(true);

        assertThatThrownBy(() -> userService.updateUser(1L, updateRequest))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("already exists");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void deleteUser_Success() {
        when(userRepository.existsById(1L)).thenReturn(true);
        doNothing().when(userRepository).deleteById(1L);

        userService.deleteUser(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void deleteUser_ThrowsResourceNotFoundException() {
        when(userRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> userService.deleteUser(1L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).deleteById(anyLong());
    }
}
