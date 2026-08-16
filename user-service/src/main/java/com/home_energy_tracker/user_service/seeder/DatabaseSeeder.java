package com.home_energy_tracker.user_service.seeder;

import com.home_energy_tracker.user_service.entity.User;
import com.home_energy_tracker.user_service.repository.UserRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Profile("seed")
public class DatabaseSeeder implements CommandLineRunner {

    private final UserRepository userRepository;

    public DatabaseSeeder(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String @NonNull ... args) {
        System.out.println("==================================================");
        System.out.println("🚀 [Seed Profile Active] Starting Database Seeder...");
        System.out.println("==================================================");

        try {
            // Clear existing users to avoid email unique key constraint violation
            userRepository.deleteAll();

            List<User> users = new ArrayList<>();
            for (int i = 1; i <= 100; i++) {
                users.add(User.builder()
                        .name("User_" + i)
                        .surname("Doe")
                        .email("user" + i + "@energytracker.com")
                        .address("Street Address Number " + i)
                        .alerting(i % 2 == 0)
                        .energyAlertingThreshold(50.0 + (i * 2.5))
                        .build());
            }

            userRepository.saveAll(users);
            System.out.println("✅ Successfully seeded 100 users directly into the database!");
        } catch (Exception e) {
            System.err.println("❌ Failed to seed database: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("==================================================");
    }
}
