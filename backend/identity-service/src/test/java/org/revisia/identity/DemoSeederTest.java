package org.revisia.identity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DemoSeederTest {
    @Test
    void seedsThirtyStudentsAndOneTeacherOnlyOnceWithHashedPasswords() {
        UserRepository repository = mock(UserRepository.class);
        Set<String> emails = new HashSet<>();
        List<UserAccount> saved = new ArrayList<>();
        when(repository.existsByEmailIgnoreCase(anyString())).thenAnswer(call -> emails.contains(call.getArgument(0)));
        when(repository.save(any(UserAccount.class))).thenAnswer(call -> {
            UserAccount account = call.getArgument(0);
            emails.add(account.getEmail());
            saved.add(account);
            return account;
        });
        BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(4);
        DemoSeeder seeder = new DemoSeeder(repository, passwords, "RevisIA2026!");
        seeder.run(null);
        seeder.run(null);
        assertEquals(31, saved.size());
        assertEquals(30, saved.stream().filter(user -> user.getRole().equals("STUDENT")).count());
        assertEquals(1, saved.stream().filter(user -> user.getRole().equals("TEACHER")).count());
        assertTrue(saved.stream().allMatch(user -> passwords.matches("RevisIA2026!", user.getPasswordHash())));
        assertTrue(saved.stream().map(UserAccount::getFullName).distinct().count() > 20);
        assertEquals(31, saved.stream().map(UserAccount::getId).distinct().count());
    }
}
