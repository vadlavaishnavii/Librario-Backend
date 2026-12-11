package com.librario.controller;

import com.librario.entity.User;
import com.librario.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void publicRegistrationAlwaysCreatesMemberEvenIfAdminRoleIsRequested() {
        AuthService.AuthResponse response = new AuthService.AuthResponse(
                "test-token", 1L, "Test Member", "member@example.com", "MEMBER");
        when(authService.register(
                "Test Member", "member@example.com", "password123", User.Role.MEMBER))
                .thenReturn(response);

        ResponseEntity<?> result = authController.register(Map.of(
                "name", "Test Member",
                "email", "member@example.com",
                "password", "password123",
                "role", "ADMIN"
        ));

        assertEquals(200, result.getStatusCode().value());
        verify(authService).register(
                "Test Member", "member@example.com", "password123", User.Role.MEMBER);
    }
}
