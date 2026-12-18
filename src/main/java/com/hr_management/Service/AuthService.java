package com.hr_management.Service;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.DTO.AuthResponse;
import com.hr_management.DTO.LoginRequest;
import com.hr_management.DTO.RegisterRequest;
import com.hr_management.ENUM.Role;
import com.hr_management.Entity.Employee;
import com.hr_management.Entity.UserAuth;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.UserAuthRepository;
import com.hr_management.Security.JwtTokenUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final UserAuthRepository repo;
    private final EmployeeRepository employeeRepo;
    private final PasswordEncoder encoder;
    private final JwtTokenUtil jwt;
    private final RefreshTokenService refreshTokens;

    public void register(RegisterRequest req) {
        if (repo.existsByUserEmail(req.userEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        UserAuth user = UserAuth.builder()
                .userName(req.userName())
                .userEmail(req.userEmail())
                .password(encoder.encode(req.password()))
                .role(Role.EMPLOYEE)
                .build();
        repo.save(user);
    }

    public AuthResponse login(LoginRequest req) {
        UserAuth user = repo.findByUserEmail(req.userEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!encoder.matches(req.password(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        Employee employee = employeeRepo.findByUserAuth_UserEmail(user.getUserEmail()).orElse(null);
        if (employee != null && employee.getJoiningDate().isAfter(LocalDate.now(ZONE))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your account will be available on your joining date");
        }
        return new AuthResponse(jwt.generateToken(user), refreshTokens.issue(user), user.getRole().name());
    }

    public AuthResponse refresh(String refreshToken) {
        RefreshTokenService.Rotated r = refreshTokens.rotate(refreshToken);
        return new AuthResponse(jwt.generateToken(r.user()), r.refreshToken(), r.user().getRole().name());
    }

    public void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }
}