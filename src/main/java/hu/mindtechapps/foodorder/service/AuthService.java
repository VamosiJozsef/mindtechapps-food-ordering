package hu.mindtechapps.foodorder.service;

import hu.mindtechapps.foodorder.domain.User;
import hu.mindtechapps.foodorder.dto.LoginRequest;
import hu.mindtechapps.foodorder.dto.LoginResponse;
import hu.mindtechapps.foodorder.dto.RegisterRequest;
import hu.mindtechapps.foodorder.dto.UserResponse;
import hu.mindtechapps.foodorder.exception.EmailAlreadyUsedException;
import hu.mindtechapps.foodorder.repository.UserRepository;
import hu.mindtechapps.foodorder.security.AppUserPrincipal;
import hu.mindtechapps.foodorder.security.JwtTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService tokenService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyUsedException(request.email());
        }
        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(request.role())
                .enabled(true)
                .build();
        return UserResponse.from(userRepository.save(user));
    }

    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
        return LoginResponse.bearer(
                tokenService.generateToken(principal),
                tokenService.getExpiration().toSeconds()
        );
    }
}
