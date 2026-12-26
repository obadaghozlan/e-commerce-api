package com.e_commerce.rest.services;

import com.e_commerce.rest.Role;
import com.e_commerce.rest.dto.authDTO.LoginRequestDTO;
import com.e_commerce.rest.dto.authDTO.RegisterRequestDTO;
import com.e_commerce.rest.dto.authDTO.LoginResponseDTO;
import com.e_commerce.rest.entity.User;
import com.e_commerce.rest.exception.EmailAlreadyExistsException;
import com.e_commerce.rest.exception.UsernameAlreadyExistsException;
import com.e_commerce.rest.repositories.UserRepository;
import com.e_commerce.rest.security.CustomUserDetailService;
import com.e_commerce.rest.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailService customUserDetailService;
    private final JwtUtil jwtUtil;


    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, CustomUserDetailService customUserDetailService,
                        JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.customUserDetailService = customUserDetailService;
        this.jwtUtil = jwtUtil;
    }

    public String registerUser (RegisterRequestDTO userRequest) {

        if(userRepository.existsByUsername(userRequest.username())) {
            throw new UsernameAlreadyExistsException("Username already exist, please Pick another one");
        }
        if(userRepository.existsByEmail(userRequest.email())) {
            throw new EmailAlreadyExistsException("Email Address is already registered");
        }

        User user = new User();
        user.setName(userRequest.name());
        user.setLastName(userRequest.lastName());
        user.setUsername(userRequest.username());
        user.setRole(Role.USER);
        user.setEmail(userRequest.email());
        user.setPassword(passwordEncoder.encode(userRequest.password()));


        userRepository.save(user);
        return "User " + userRequest.username() + " has been registered";
    }

    public LoginResponseDTO loginUser(LoginRequestDTO userRequest){
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(userRequest.username(), userRequest.password()));
        UserDetails userDetails = customUserDetailService.loadUserByUsername(userRequest.username());
        String token =  jwtUtil.generateToken(userDetails);

        return new LoginResponseDTO(token);
    }


}
