package me.twintailedfoxxx.linkshortener.identity.service;

import me.twintailedfoxxx.linkshortener.identity.JwtService;
import me.twintailedfoxxx.linkshortener.identity.TokenType;
import me.twintailedfoxxx.linkshortener.identity.dto.AuthResponse;
import me.twintailedfoxxx.linkshortener.identity.entity.RefreshToken;
import me.twintailedfoxxx.linkshortener.identity.entity.User;
import me.twintailedfoxxx.linkshortener.identity.repository.RefreshTokenRepository;
import me.twintailedfoxxx.linkshortener.identity.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder encoder;

    public AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder encoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(String username, String password) {
        if(userRepository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use");
        }

        String hashedPassword = encoder.encode(password);
        User user = new User(username, hashedPassword);
        User savedUser = userRepository.save(user);
        String token = jwtService.generateToken(savedUser.getUserId(), savedUser.getUsername());
        String refreshToken = jwtService.generateRefreshToken(savedUser.getUsername());
        Instant refreshTokenExpiration = Instant.now().plus(7, ChronoUnit.DAYS);
        RefreshToken savedRefreshToken = refreshTokenRepository.save(new RefreshToken(username, refreshToken,
                refreshTokenExpiration));

        return new AuthResponse(token, savedRefreshToken.getToken());
    }

    public AuthResponse login(String username, String password) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if(userOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This pair of username and password do not exist");
        }

        User user = userOpt.get();
        String hashedPassword = user.getPassword();

        if(hashedPassword == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "We have some problems in our end. Please reach out to us for further help.");
        }

        if(!encoder.matches(password, hashedPassword)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This pair of username and password do not exist");
        }

        String token = jwtService.generateToken(user.getUserId(), username);
        String refreshToken = jwtService.generateRefreshToken(username);

        if(refreshTokenRepository.findByUsername(username).isPresent()) {
            refreshTokenRepository.deleteByUsername(username);
        }

        Instant refreshTokenExpiration = Instant.now().plus(7, ChronoUnit.DAYS);
        RefreshToken savedRefreshToken = refreshTokenRepository.save(new RefreshToken(username, refreshToken,
                refreshTokenExpiration));

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return new AuthResponse(token, savedRefreshToken.getToken());
    }

    public Map<String, String> refreshToken(String token) {
        Optional<RefreshToken> storedToken = refreshTokenRepository.findByToken(token);
        if(storedToken.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token not found");
        }

        RefreshToken refreshToken = storedToken.get();
        if(!jwtService.isValid(token, TokenType.REFRESH)) {
            refreshTokenRepository.delete(refreshToken);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }

        String username = refreshToken.getUsername();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        String newToken = jwtService.generateToken(user.getUserId(), username);
        String newRefreshToken = jwtService.generateRefreshToken(username);

        refreshTokenRepository.delete(refreshToken);
        refreshTokenRepository.save(new RefreshToken(username, newRefreshToken, Instant.now().plus(7, ChronoUnit.DAYS)));

        return Map.of(
            "token", newToken,
            "refreshToken", newRefreshToken
        );
    }
}