package com.home_energy_tracker.user_service.service;

import com.home_energy_tracker.user_service.dto.UserCreateRequest;
import com.home_energy_tracker.user_service.dto.UserResponse;
import com.home_energy_tracker.user_service.dto.UserUpdateRequest;
import com.home_energy_tracker.user_service.entity.User;
import com.home_energy_tracker.user_service.exception.EmailAlreadyExistsException;
import com.home_energy_tracker.user_service.exception.ResourceNotFoundException;
import com.home_energy_tracker.user_service.mapper.UserMapper;
import com.home_energy_tracker.user_service.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException("A user with email '" + request.email() + "' already exists");
        }

        User user = userMapper.toEntity(request);
        User saved = userRepository.save(user);
        return userMapper.toResponse(saved);
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User with ID '" + id + "' not found"));
        return userMapper.toResponse(user);
    }

    public boolean existsById(Long id) {
        return userRepository.existsById(id);
    }

    public Page<UserResponse> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable)
                .map(userMapper::toResponse);
    }

    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User with ID '" + id + "' not found"));

        // Check for email collision if updating to a different email
        if (!user.getEmail().equalsIgnoreCase(request.email()) &&
                userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException("A user with email '" + request.email() + "' already exists");
        }

        userMapper.updateEntity(request, user);
        User updated = userRepository.save(user);
        return userMapper.toResponse(updated);
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User with ID '" + id + "' not found");
        }
        userRepository.deleteById(id);
    }
}
