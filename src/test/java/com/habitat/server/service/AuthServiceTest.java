package com.habitat.server.service;

import com.habitat.server.dto.AuthResponse;
import com.habitat.server.dto.LoginRequest;
import com.habitat.server.dto.RegisterRequest;
import com.habitat.server.exception.EmailAlreadyRegisteredException;
import com.habitat.server.exception.InvalidCredentialsException;
import com.habitat.server.model.User;
import com.habitat.server.repository.UserRepository;
import com.habitat.server.security.JwtService;
import com.habitat.server.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_newEmail_savesHashedPasswordAndReturnsToken() {
        RegisterRequest request = new RegisterRequest("New.User@Example.com", "correct-password");
        when(userRepository.existsByEmail("new.user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("correct-password")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            setId(user, 1L);
            return user;
        });
        when(jwtService.generateToken(1L, "new.user@example.com")).thenReturn("a-jwt");

        AuthResponse response = authService.register(request);

        assertThat(response.token()).isEqualTo("a-jwt");
        assertThat(response.email()).isEqualTo("new.user@example.com");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        org.mockito.Mockito.verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail())
            .as("email is normalized to lowercase before being stored")
            .isEqualTo("new.user@example.com");
        assertThat(captor.getValue().getPasswordHash())
            .as("the raw password must never be stored")
            .isEqualTo("hashed");
    }

    @Test
    void register_emailAlreadyRegistered_throwsWithoutSaving() {
        RegisterRequest request = new RegisterRequest("taken@example.com", "correct-password");
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
            .isInstanceOf(EmailAlreadyRegisteredException.class);

        org.mockito.Mockito.verify(userRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void login_validCredentials_returnsToken() {
        LoginRequest request = new LoginRequest("User@Example.com", "correct-password");
        UserPrincipal principal = new UserPrincipal(1L, "user@example.com", "hashed");
        when(authenticationManager.authenticate(any()))
            .thenReturn(new TestingAuthenticationToken(principal, null));
        when(jwtService.generateToken(1L, "user@example.com")).thenReturn("a-jwt");

        AuthResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("a-jwt");
        assertThat(response.email()).isEqualTo("user@example.com");
    }

    @Test
    void login_badCredentials_throwsInvalidCredentialsException() {
        LoginRequest request = new LoginRequest("user@example.com", "wrong-password");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad creds"));

        assertThatThrownBy(() -> authService.login(request))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    private static void setId(User user, long id) {
        try {
            java.lang.reflect.Field field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
