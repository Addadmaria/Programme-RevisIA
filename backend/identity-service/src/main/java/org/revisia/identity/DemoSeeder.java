package org.revisia.identity;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoSeeder implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String demoPassword;
    private static final String[] FIRST_NAMES = {
        "Amine", "Sarah", "Yasmine", "Karim", "Lina", "Youssef", "Nora", "Adam", "Inès", "Rayan",
        "Salma", "Mehdi", "Aya", "Samir", "Meriem", "Nassim", "Leïla", "Walid", "Sofia", "Idriss"
    };
    private static final String[] LAST_NAMES = {
        "Benali", "Mansouri", "Haddad", "Bensaïd", "Amrani", "Saïdi", "Alaoui", "Rahmani", "Bennani", "Kaci"
    };

    public DemoSeeder(UserRepository users, PasswordEncoder passwords,
                      @Value("${app.demo-password}") String demoPassword) {
        this.users = users;
        this.passwords = passwords;
        if (demoPassword.getBytes(StandardCharsets.UTF_8).length > 72 || demoPassword.length() < 8) {
            throw new IllegalStateException("DEMO_PASSWORD doit contenir 8 caractères minimum et 72 octets maximum.");
        }
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Random random = new Random(2026L);
        addIfMissing("teacher@revisia.local", "Camille Martin", "TEACHER");
        for (int i = 1; i <= 30; i++) {
            String name = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)] + " "
                    + LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            addIfMissing("student%02d@revisia.local".formatted(i), name, "STUDENT");
        }
    }

    private void addIfMissing(String email, String name, String role) {
        if (!users.existsByEmailIgnoreCase(email)) {
            String id = UUID.nameUUIDFromBytes(email.getBytes(StandardCharsets.UTF_8)).toString();
            users.save(new UserAccount(id, email, name, role, passwords.encode(demoPassword)));
        }
    }
}
