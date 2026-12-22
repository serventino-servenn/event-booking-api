package com.eventbookingapi.config;


import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.eventbookingapi.repository.UserRepository;

@Configuration
public class DemoUserPasswordSync {

    @Bean
    CommandLineRunner syncDemoUserPasswords(UserRepository userRepository, PasswordEncoder encoder) {
        return args -> {
            List<String> demoEmails = List.of("admin@eventbooking.local", "demo@eventbooking.local");
            for (String email : demoEmails) {
                userRepository.findByEmail(email).ifPresent(user -> {
                    if (!encoder.matches("Password123!", user.getPassword())) {
                        user.setPasswordHash(encoder.encode("Password123!"));
                        userRepository.save(user);
                    }
                });
            }
        };
    }
}

