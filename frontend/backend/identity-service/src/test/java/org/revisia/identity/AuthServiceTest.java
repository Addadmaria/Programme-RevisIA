package org.revisia.identity;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.revisia.identity.AuthDtos.*;

class AuthServiceTest {
    private static final String SECRET = "test-jwt-secret-of-at-least-thirty-two-bytes";
    private UserRepository users;
    private BCryptPasswordEncoder passwords;
    private AuthService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        passwords = new BCryptPasswordEncoder(4);
        service = new AuthService(users, passwords, new IdentityCryptoConfig().jwtEncoder(SECRET));
    }

    @Test
    void validPasswordProducesSignedRoleAndSubjectWithTwoHourExpiry() {
        UserAccount user = new UserAccount("student-1", "student01@revisia.local", "Sarah Benali", "STUDENT",
                passwords.encode("RevisIA2026!"));
        when(users.findByEmailIgnoreCase("student01@revisia.local")).thenReturn(Optional.of(user));
        LoginResponse response = service.login(new LoginRequest("STUDENT01@REVISIA.LOCAL", "RevisIA2026!"));
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(
                new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256).build();
        var jwt = decoder.decode(response.token());
        assertEquals("student-1", jwt.getSubject());
        assertEquals("STUDENT", jwt.getClaimAsString("role"));
        assertEquals("revisia", jwt.getClaimAsString("iss"));
        assertEquals(7200, jwt.getExpiresAt().getEpochSecond() - jwt.getIssuedAt().getEpochSecond());
        assertEquals(7200, response.expiresIn());
        assertEquals("Sarah Benali", response.user().fullName());
    }

    @Test
    void wrongAndUnknownAccountsHaveSameUnauthorizedMessage() {
        when(users.findByEmailIgnoreCase("teacher@revisia.local")).thenReturn(Optional.of(
                new UserAccount("teacher-1", "teacher@revisia.local", "Teacher", "TEACHER", passwords.encode("secret"))));
        when(users.findByEmailIgnoreCase("missing@revisia.local")).thenReturn(Optional.empty());
        var wrong = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("teacher@revisia.local", "bad")));
        var missing = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("missing@revisia.local", "bad")));
        assertEquals(401, wrong.getStatusCode().value());
        assertEquals(wrong.getReason(), missing.getReason());
    }

    @Test
    void shortJwtSecretIsRejected() {
        assertThrows(IllegalStateException.class, () -> new IdentityCryptoConfig().jwtEncoder("short"));
    }
}
