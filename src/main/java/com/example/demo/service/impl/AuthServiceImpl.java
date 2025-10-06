package com.example.demo.service.impl;

import com.example.demo.service.AuthService;
import org.springframework.stereotype.Service; // <-- KEY IMPORT

// 🔑 KEY ANNOTATION: Marks this class as a Spring Service bean
@Service 
public class AuthServiceImpl implements AuthService {

    @Override
    public String authenticateUser(String authHeader) {
        // Actual logic to validate token and return user ID
        if (authHeader != null && authHeader.startsWith("Bearer ") && authHeader.endsWith("valid-token")) {
            return "user-id-456"; 
        }
        return null; 
    }
}