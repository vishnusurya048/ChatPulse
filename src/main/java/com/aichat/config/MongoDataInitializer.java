package com.aichat.config;

import com.aichat.entity.User;
import com.aichat.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class MongoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MongoDataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public MongoDataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByUsername("AI_BOT")) {
            User aiBot = User.builder()
                    .username("AI_BOT")
                    .email("aibot@system.com")
                    .password(passwordEncoder.encode("AI_BOT_SYSTEM_PASSWORD_NOT_FOR_LOGIN"))
                    .role("AI")
                    .online(true)
                    .build();
            userRepository.save(aiBot);
            log.info("AI_BOT user seeded into MongoDB");
        } else {
            userRepository.findByUsername("AI_BOT").ifPresent(bot -> {
                bot.setOnline(true);
                userRepository.save(bot);
            });
            log.info("AI_BOT already exists in MongoDB");
        }
    }
}
