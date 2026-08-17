package com.home_energy_tracker.user_service;

import com.home_energy_tracker.user_service.entity.User;
import com.home_energy_tracker.user_service.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "spring.grpc.server.port=0")
@Slf4j
class UserServiceApplicationTests {

    private static final int NUMBER_OF_USERS = 10;
    @Autowired
    private UserRepository userRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void testDatabaseConnectionAndMigration() {
        User user = User.builder()
                .name("Integration")
                .surname("Test")
                .email("integration.test@example.com")
                .address("Docker Network")
                .alerting(true)
                .energyAlertingThreshold(100.0)
                .build();

        User saved = userRepository.save(user);
        assertThat(saved.getId()).isNotNull();

        User found = userRepository.findById(saved.getId()).orElse(null);
        assertThat(found).isNotNull();
        assertThat(found.getEmail()).isEqualTo("integration.test@example.com");

        userRepository.delete(found);
    }

    @Disabled
    @Test
    void addUsersToDB() {
        for (int i = 1; i <= NUMBER_OF_USERS; i++) {
            User user = User.builder()
                    .name("User" + i)
                    .surname("Surname" + i)
                    .email("user" + i + "@example.com")
                    .address(i + " Example St")
                    .alerting(i % 2 == 0)
                    .energyAlertingThreshold(1000.0 + i)
                    .build();
            userRepository.save(user);
        }
        log.info("User Repository populated successfully");
    }
}
