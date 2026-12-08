package com.e_commerce.rest.controller;


import com.e_commerce.rest.dto.authDTO.LoginRequestDTO;
import com.e_commerce.rest.dto.authDTO.RegisterRequestDTO;
import com.e_commerce.rest.dto.authDTO.LoginResponseDTO;
import com.e_commerce.rest.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/auth/register")
    @Operation(summary = "Register")
    public ResponseEntity<String> RegisterUser(@Valid @RequestBody  RegisterRequestDTO user) {
        userService.registerUser(user);
        return new ResponseEntity<>("User registered successfully",HttpStatus.CREATED);
    }

    @PostMapping("/auth/login")
    @Operation(summary = "Login")
    public ResponseEntity<LoginResponseDTO> loginUser(@Valid @RequestBody  LoginRequestDTO user) {
        return ResponseEntity.ok(userService.loginUser(user));
    }

}
