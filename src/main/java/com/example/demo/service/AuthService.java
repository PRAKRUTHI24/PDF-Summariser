package com.example.demo.service;

public interface AuthService {
    // Returns the userId if valid, or null if unauthorized.
    String authenticateUser(String authHeader);
}