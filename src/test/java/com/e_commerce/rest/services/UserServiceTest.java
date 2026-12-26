package com.e_commerce.rest.services;

import com.e_commerce.rest.Role;
import com.e_commerce.rest.dto.authDTO.LoginRequestDTO;
import com.e_commerce.rest.dto.authDTO.LoginResponseDTO;
import com.e_commerce.rest.dto.authDTO.RegisterRequestDTO;
import com.e_commerce.rest.entity.User;
import com.e_commerce.rest.exception.UsernameAlreadyExistsException;
import com.e_commerce.rest.repositories.UserRepository;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private CustomUserDetailService customUserDetailService;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private UserService userService;

    private final RegisterRequestDTO registerRequest =
            new RegisterRequestDTO("Test", "test@example.com", "User", "usertest", "passwordtest123");

    private final LoginRequestDTO loginRequest =
            new LoginRequestDTO("usertest", "passwordtest123");

    @Test
    void registerUser_shouldSaveNewUserWithEncodedPasswordAndUserRole() {
        when(passwordEncoder.encode("passwordtest123")).thenReturn("hashed_password");

        userService.registerUser(registerRequest);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertNull(saved.getId());
        assertEquals("Test", saved.getName());
        assertEquals("User", saved.getLastName());
        assertEquals("test@example.com", saved.getEmail());
        assertEquals("usertest", saved.getUsername());
        assertEquals("hashed_password", saved.getPassword());
        assertEquals(Role.USER, saved.getRole());
    }

    @Test
    void registerUser_shouldThrowAndNotSave_whenUsernameIsTaken() {
        when(userRepository.existsByUsername("usertest")).thenReturn(true);

        assertThrows(UsernameAlreadyExistsException.class, () -> userService.registerUser(registerRequest));

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginUser_shouldThrowException_whenCredentialsAreWrong() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad Credentials"));

        assertThrows(BadCredentialsException.class, () -> userService.loginUser(loginRequest));

        verify(jwtUtil, never()).generateToken(any());
    }

    @Test
    void loginUser_shouldReturnToken() {
        UserDetails userDetails = mock(UserDetails.class);

        when(authenticationManager.authenticate(any())).thenReturn(mock(Authentication.class));
        when(customUserDetailService.loadUserByUsername("usertest")).thenReturn(userDetails);
        when(jwtUtil.generateToken(userDetails)).thenReturn("fake-jwt-token");

        LoginResponseDTO result = userService.loginUser(loginRequest);

        assertEquals("fake-jwt-token", result.token());
    }
}
