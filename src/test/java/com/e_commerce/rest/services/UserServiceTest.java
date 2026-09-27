package com.e_commerce.rest.services;

import com.e_commerce.rest.Role;
import com.e_commerce.rest.entity.User;
import com.e_commerce.rest.repositories.UserRepository;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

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

    @Test
    void registerUser_shouldEncodePassword() {
        User user = new User();
        user.setPassword("1234");

        when(passwordEncoder.encode("1234")).thenReturn("hashed_password");

        userService.registerUser(user);
        assertEquals("hashed_password", user.getPassword());

    }

    @Test
    void registerUser_shouldAlwaysAssignAsRoleUser() {
        User user = new User();
        user.setRole(Role.ADMIN);

        userService.registerUser(user);

        assertEquals(Role.USER, user.getRole());
    }

    @Test
    void registerUser_makeSureSaveIsCalled() {
        User user = new User();
        userService.registerUser(user);
        verify(userRepository).save(user);
    }


    @Test
    void loginUser_shouldThrowException_whenCredentialsAreWrong() {

        String username = "usertest";
        String password = "passwordtest";

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);


        when(authenticationManager.authenticate(any())).
                thenThrow(new BadCredentialsException("Bad Credentials"));

        assertThrows(BadCredentialsException.class, () -> {
            userService.loginUser(user);
        });
    }

    @Test
    void loginUser_shouldReturnToken() {

        User user = new User();
        user.setUsername("usertest");
        user.setPassword("passwordtest");

        UserDetails userDetails = mock(UserDetails.class);

        when(authenticationManager.authenticate(any()))
                .thenReturn(mock(Authentication.class));
        when(customUserDetailService.loadUserByUsername("usertest")).thenReturn(userDetails);
        when(jwtUtil.generateToken(userDetails)).thenReturn("fake-jwt-token");

        String result = userService.loginUser(user);

        assertNotNull(result);
        assertEquals("fake-jwt-token", result);
    }


}
