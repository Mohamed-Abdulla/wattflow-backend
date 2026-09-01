package com.wattflow.user_service.security;

import com.wattflow.user_service.entity.User;
import com.wattflow.user_service.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("userSecurity")
public class UserSecurity {
    private final UserRepository users;

    public UserSecurity(UserRepository users) {
        this.users = users;
    }

    public boolean isOwner(Long userId, Authentication authentication) {
        if (userId == null || authentication == null) return false;
        User user = users.findById(userId).orElse(null);
        return user != null && authentication.getName().equals(user.getIdentitySubject());
    }
}
