package com.github.matheusmarqs1.study_slot.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.github.matheusmarqs1.study_slot.dto.request.LoginRequest;
import com.github.matheusmarqs1.study_slot.dto.response.LoginResponse;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request){
        Authentication auth = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        String email = auth.getName();
        String role = auth.getAuthorities().stream().iterator().next().getAuthority();

        String token = jwtService.generateToken(email, role);

        return new LoginResponse(token);
    } 
    

}
