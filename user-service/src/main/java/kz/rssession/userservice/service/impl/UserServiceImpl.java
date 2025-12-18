package kz.rssession.userservice.service.impl;

import kz.rssession.commons.client.ProfileClient;
import kz.rssession.commons.dto.user.*;
import kz.rssession.commons.enums.PreferredContact;
import kz.rssession.commons.enums.TariffType;
import kz.rssession.userservice.mapper.UserMapper;
import kz.rssession.userservice.model.UserEntity;
import kz.rssession.userservice.repository.UserRepository;
import kz.rssession.userservice.service.KeycloakService;
import kz.rssession.userservice.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final KeycloakService keycloakService;
    private final ProfileClient profileClient;

    @Autowired
    public UserServiceImpl(final UserRepository userRepository,
                           final UserMapper userMapper,
                           final KeycloakService keycloakService,
                           final ProfileClient profileClient) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.keycloakService = keycloakService;
        this.profileClient = profileClient;
    }

    @Override
    public UserResponseDto createUser(CreateUserRequestDto request) {
        log.info("Starting user registration process for email: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("User with email {} already exists in database", request.getEmail());
            throw new IllegalArgumentException("User with email " + request.getEmail() + " already exists");
        }

        UUID keycloakUserId = null;
        try {
            log.info("Registering user in Keycloak for email: {}", request.getEmail());
            keycloakUserId = keycloakService.registerUser(
                    request.getEmail(),
                    request.getPassword(),
                    request.getEmail()
            );
            log.info("User successfully registered in Keycloak with ID: {}", keycloakUserId);

            log.info("Creating user in database with Keycloak ID: {}", keycloakUserId);
            UserEntity user = userMapper.toEntity(request);
            user.setId(keycloakUserId);
            user.setPasswordHash(null);

            if (user.getPreferredContact() == null) {
                user.setPreferredContact(PreferredContact.EMAIL);
            }

            if (user.getTariffType() == null) {
                user.setTariffType(TariffType.ECONOMY);
            }

            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());

            UserEntity savedUser = userRepository.save(user);
            log.info("User successfully created in database with ID: {}", savedUser.getId());

            try {
                log.info("Creating profile for user {}", savedUser.getId());
                String username = generateUniqueUsername(savedUser.getEmail(), savedUser.getId());
                String defaultName = savedUser.getEmail().split("@")[0];
                if (defaultName.length() > 0) {
                    defaultName = defaultName.substring(0, 1).toUpperCase() + 
                                 (defaultName.length() > 1 ? defaultName.substring(1) : "");
                }
                
                CreateProfileRequestDto profileRequest = CreateProfileRequestDto.builder()
                        .userId(savedUser.getId())
                        .username(username)
                        .name(defaultName)
                        .bio("Welcome to my profile!")
                        .build();
                
                profileClient.createProfile(profileRequest);
                log.info("Profile successfully created for user {} with username {}", savedUser.getId(), username);
            } catch (Exception profileException) {
                log.error("Failed to create profile for user {}. User created but profile creation failed: {}",
                        savedUser.getId(), profileException.getMessage(), profileException);
            }

            return userMapper.toDto(savedUser);
        } catch (Exception e) {
            if (keycloakUserId != null) {
                log.error("Failed to create user in database. Attempting to rollback Keycloak user creation for ID: {}",
                        keycloakUserId, e);
                try {
                    keycloakService.deleteUser(keycloakUserId);
                    log.info("Successfully rolled back Keycloak user creation for ID: {}", keycloakUserId);
                } catch (Exception rollbackException) {
                    log.error("Failed to rollback Keycloak user creation for ID: {}. Manual cleanup required.",
                            keycloakUserId, rollbackException);
                }
            }
            throw new RuntimeException("Failed to create user: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponseDto loginUser(LoginUserRequestDto request) {
        log.info("Attempting to login user with email: {}", request.getEmail());

        UserEntity userEntity = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User with email " + request.getEmail() + " not found"));

        Map<String, Object> tokenResponse = keycloakService.loginUser(request.getEmail(), request.getPassword());

        LoginResponseDto loginResponse = LoginResponseDto.builder()
                .accessToken((String) tokenResponse.get("access_token"))
                .refreshToken((String) tokenResponse.get("refresh_token"))
                .tokenType((String) tokenResponse.get("token_type"))
                .expiresIn(tokenResponse.get("expires_in") != null ?
                        Long.valueOf(tokenResponse.get("expires_in").toString()) : null)
                .refreshExpiresIn(tokenResponse.get("refresh_expires_in") != null ?
                        Long.valueOf(tokenResponse.get("refresh_expires_in").toString()) : null)
                .userId(userEntity.getId())
                .email(userEntity.getEmail())
                .build();

        log.info("User successfully logged in. User ID: {}", userEntity.getId());
        return loginResponse;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponseDto refreshToken(RefreshTokenRequestDto request) {
        log.info("Attempting to refresh token");

        Map<String, Object> tokenResponse = keycloakService.refreshToken(request.getRefreshToken());

        UUID userId = null;
        String email = null;

        if (tokenResponse.containsKey("userId")) {
            userId = UUID.fromString(tokenResponse.get("userId").toString());
        }
        if (tokenResponse.containsKey("email")) {
            email = (String) tokenResponse.get("email");
        }

        if (userId == null && email != null) {
            UserEntity userEntity = userRepository.findByEmail(email).orElse(null);
            if (userEntity != null) {
                userId = userEntity.getId();
            }
        }

        String newRefreshToken = (String) tokenResponse.get("refresh_token");
        if (newRefreshToken == null) {
            log.warn("WARNING: No refresh_token in refresh response. This may indicate a configuration issue.");
        } else if (!newRefreshToken.equals(request.getRefreshToken())) {
            log.info("New refresh token issued. Old token is now invalid (Refresh Token Rotation).");
        }

        LoginResponseDto refreshResponse = LoginResponseDto.builder()
                .accessToken((String) tokenResponse.get("access_token"))
                .refreshToken(newRefreshToken)
                .tokenType((String) tokenResponse.get("token_type"))
                .expiresIn(tokenResponse.get("expires_in") != null ?
                        Long.valueOf(tokenResponse.get("expires_in").toString()) : null)
                .refreshExpiresIn(tokenResponse.get("refresh_expires_in") != null ?
                        Long.valueOf(tokenResponse.get("refresh_expires_in").toString()) : null)
                .userId(userId)
                .email(email)
                .build();

        log.info("Token successfully refreshed. User ID: {}, New refresh token length: {}",
                userId, newRefreshToken != null ? newRefreshToken.length() : 0);
        return refreshResponse;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getUserById(UUID userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with id " + userId + " not found"));
        return userMapper.toDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public UserResponseDto updateUser(UUID userId, UpdateUserRequestDto request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with id " + userId + " not found"));

        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new IllegalArgumentException("User with email " + request.getEmail() + " already exists");
            }
        }

        userMapper.updateEntityFromDto(request, user);

        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            keycloakService.updateUserPassword(userId, request.getPassword());
        }

        user.setUpdatedAt(LocalDateTime.now());
        UserEntity updatedUser = userRepository.save(user);
        return userMapper.toDto(updatedUser);
    }

    @Override
    public void deleteUser(UUID userId) {
        log.info("Starting user deletion process for ID: {}", userId);

        if (!userRepository.existsById(userId)) {
            log.warn("User with ID {} not found in database", userId);
            throw new IllegalArgumentException("User with id " + userId + " not found");
        }

        try {
            log.info("Deleting user from Keycloak with ID: {}", userId);
            keycloakService.deleteUser(userId);
            log.info("User successfully deleted from Keycloak with ID: {}", userId);
        } catch (Exception e) {
            log.error("Failed to delete user from Keycloak with ID: {}. Continuing with database deletion.",
                    userId, e);
        }

        log.info("Deleting user from database with ID: {}", userId);
        userRepository.deleteById(userId);
        log.info("User successfully deleted from database with ID: {}", userId);
    }

    /**
     * Generate unique username from email address
     * Takes the part before @ and adds UUID-based suffix to ensure uniqueness
     */
    private String generateUniqueUsername(String email, UUID userId) {
        String baseUsername = email.split("@")[0].toLowerCase()
                .replaceAll("[^a-z0-9]", ""); // Remove special characters
        
        // Ensure username is at least 3 characters
        if (baseUsername.length() < 3) {
            baseUsername = baseUsername + "user";
        }
        
        // Limit to 25 characters to leave room for suffix
        if (baseUsername.length() > 25) {
            baseUsername = baseUsername.substring(0, 25);
        }
        
        // Use first 8 characters of userId UUID to ensure uniqueness
        String uuidSuffix = userId.toString().replace("-", "").substring(0, 8);
        return baseUsername + uuidSuffix;
    }
}

