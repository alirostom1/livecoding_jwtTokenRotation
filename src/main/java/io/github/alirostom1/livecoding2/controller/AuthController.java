package io.github.alirostom1.livecoding2.controller;

import io.github.alirostom1.livecoding2.dto.LoginRequest;
import io.github.alirostom1.livecoding2.dto.RefreshRequest;
import io.github.alirostom1.livecoding2.dto.RegisterRequest;
import io.github.alirostom1.livecoding2.dto.TokenPair;
import io.github.alirostom1.livecoding2.service.AuthService;
import io.github.alirostom1.livecoding2.service.JWTService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final JWTService jWTService;


    @PostMapping("/register")
    public ResponseEntity<TokenPair> register(
            @Valid @RequestBody RegisterRequest request
            ){
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }
    @PostMapping("/login")
    public ResponseEntity<TokenPair> login(
            @Valid @RequestBody LoginRequest request
    ){
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenPair> refresh(@Valid @RequestBody RefreshRequest request){
        return ResponseEntity.ok(authService.refresh(request.getRefreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(){
        authService.logout();
        return ResponseEntity.ok("Logged out successfully");
    }

}
