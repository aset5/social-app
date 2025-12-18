package kz.rssession.userservice.controller;

import kz.rssession.commons.dto.user.CreateUserRequestDto;
import kz.rssession.commons.dto.user.LoginUserRequestDto;
import kz.rssession.commons.dto.user.LoginResponseDto;
import kz.rssession.commons.dto.user.RefreshTokenRequestDto;
import kz.rssession.commons.dto.user.UpdateUserRequestDto;
import kz.rssession.commons.dto.user.UserResponseDto;
import kz.rssession.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDto createUser(@RequestBody CreateUserRequestDto request) {
        log.info("Received createUser request for email: {}", request.getEmail());
        return userService.createUser(request);
    }

    @PostMapping("/login")
    public LoginResponseDto loginUser(@RequestBody LoginUserRequestDto request) {
        log.info("Received loginUser request for email: {}", request.getEmail());
        try {
            LoginResponseDto response = userService.loginUser(request);
            log.info("Login successful for email: {}", request.getEmail());
            return response;
        } catch (Exception e) {
            log.error("Login failed for email: {}, error: {}", request.getEmail(), e.getMessage(), e);
            throw e;
        }
    }

    @PostMapping("/refresh")
    public LoginResponseDto refreshToken(@RequestBody RefreshTokenRequestDto request) {
        log.info("Received refreshToken request");
        try {
            return userService.refreshToken(request);
        } catch (IllegalArgumentException e) {
            log.warn("Token refresh failed due to invalid input: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Token refresh failed: {}", e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/{userId}")
    public UserResponseDto getUserById(@PathVariable UUID userId) {
        return userService.getUserById(userId);
    }

    @GetMapping
    public List<UserResponseDto> getAllUsers() {
        return userService.getAllUsers();
    }

    @PutMapping("/{userId}")
    public UserResponseDto updateUser(@PathVariable UUID userId, @RequestBody UpdateUserRequestDto request) {
        return userService.updateUser(userId, request);
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable UUID userId) {
        userService.deleteUser(userId);
    }
}