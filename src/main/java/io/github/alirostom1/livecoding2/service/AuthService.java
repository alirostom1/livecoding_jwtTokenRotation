package io.github.alirostom1.livecoding2.service;

import io.github.alirostom1.livecoding2.dto.LoginRequest;
import io.github.alirostom1.livecoding2.dto.RefreshRequest;
import io.github.alirostom1.livecoding2.dto.RegisterRequest;
import io.github.alirostom1.livecoding2.dto.TokenPair;
import io.github.alirostom1.livecoding2.enums.Role;
import io.github.alirostom1.livecoding2.model.User;
import io.github.alirostom1.livecoding2.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JWTService jwtService;
    private final PasswordEncoder passwordEncoder;

    public TokenPair register(RegisterRequest request){
        if(userRepository.existsByEmail(request.getEmail())){
            throw new RuntimeException("email already exists");
        }
        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.valueOf(request.getRole()))
                .build();
        User savedUser = userRepository.save(user);
        return jwtService.generateTokenPair(savedUser);
    }

    public TokenPair login(LoginRequest request){
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(),request.getPassword())
        );
        User user = (User) authentication.getPrincipal();
        return jwtService.generateTokenPair(user);
    }

    public TokenPair refresh(String token){
        return jwtService.validateAndRotateToken(token);
    }

    public void logout(){
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        jwtService.invalidateTokens(user.getId());
    }

}
