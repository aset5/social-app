package kz.rssession.userservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeycloakService {

    private final Keycloak keycloak;
    private final RestTemplate restTemplate;

    @Value("${keycloak.server-url}")
    private String serverUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${keycloak.client-secret}")
    private String clientSecret;

    public UUID registerUser(String email, String password, String username) {
        try {
            RealmResource realmResource = keycloak.realm(realm);
            UsersResource usersResource = realmResource.users();

            UserRepresentation user = getRepresentation(email, password, username);

            Response response = usersResource.create(user);

            if (response.getStatus() != Response.Status.CREATED.getStatusCode()) {
                throw new RuntimeException("Keycloak user creation failed: " +
                        response.readEntity(String.class));
            }

            String userId = response.getLocation().getPath()
                    .substring(response.getLocation().getPath().lastIndexOf('/') + 1);

            RoleRepresentation role = realmResource.roles()
                    .get("ROLE_USER")
                    .toRepresentation();

            realmResource.users()
                    .get(userId)
                    .roles()
                    .realmLevel()
                    .add(List.of(role));

            response.close();
            return UUID.fromString(userId);

        } catch (Exception e) {
            throw new RuntimeException("Error registering user in Keycloak", e);
        }
    }

    private static UserRepresentation getRepresentation(String email, String password, String username) {
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(true);
        user.setEmail(email);
        user.setUsername(username != null && !username.isBlank() ? username : email);
        user.setEmailVerified(false);

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(false);

        user.setCredentials(List.of(credential));
        return user;
    }

    public UserRepresentation getUserByEmail(String email) {
        try {
            RealmResource realmResource = keycloak.realm(realm);
            UsersResource usersResource = realmResource.users();
            List<UserRepresentation> users = usersResource.searchByEmail(email, true);
            return users.isEmpty() ? null : users.get(0);
        } catch (Exception e) {
            log.error("Error getting user from Keycloak by email: {}", email, e);
            return null;
        }
    }

    public UserRepresentation getUserById(UUID userId) {
        try {
            RealmResource realmResource = keycloak.realm(realm);
            UsersResource usersResource = realmResource.users();
            return usersResource.get(userId.toString()).toRepresentation();
        } catch (Exception e) {
            log.error("Error getting user from Keycloak by ID: {}", userId, e);
            return null;
        }
    }

    public boolean userExistsByEmail(String email) {
        try {
            RealmResource realmResource = keycloak.realm(realm);
            UsersResource usersResource = realmResource.users();
            List<UserRepresentation> users = usersResource.searchByEmail(email, true);
            return !users.isEmpty();
        } catch (jakarta.ws.rs.ForbiddenException e) {
            log.warn("HTTP 403 Forbidden when checking user existence. Keycloak client may not be configured correctly.");
            return false;
        } catch (Exception e) {
            log.error("Error checking user existence in Keycloak by email: {}", email, e);
            return false;
        }
    }

    public void deleteUser(UUID userId) {
        try {
            RealmResource realmResource = keycloak.realm(realm);
            UsersResource usersResource = realmResource.users();
            usersResource.get(userId.toString()).remove();
            log.info("User deleted from Keycloak with ID: {}", userId);
        } catch (Exception e) {
            log.error("Error deleting user from Keycloak with ID: {}", userId, e);
            throw new RuntimeException("Error deleting user from Keycloak: " + e.getMessage(), e);
        }
    }

    public void updateUserPassword(UUID userId, String newPassword) {
        try {
            RealmResource realmResource = keycloak.realm(realm);
            UsersResource usersResource = realmResource.users();

            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(newPassword);
            credential.setTemporary(false);

            usersResource.get(userId.toString()).resetPassword(credential);
            log.info("Password updated for user in Keycloak with ID: {}", userId);
        } catch (Exception e) {
            log.error("Error updating password for user in Keycloak with ID: {}", userId, e);
            throw new RuntimeException("Error updating password in Keycloak: " + e.getMessage(), e);
        }
    }

    public Map<String, Object> loginUser(String email, String password) {
        try {
            log.info("Attempting to login user with email: {}", email);

            String tokenUrl = String.format("%s/realms/%s/protocol/openid-connect/token",
                    serverUrl, realm);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "password");
            body.add("client_id", clientId);
            body.add("client_secret", clientSecret);
            body.add("username", email);
            body.add("password", password);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = restTemplate.postForEntity(
                    tokenUrl, request, (Class<Map<String, Object>>) (Class<?>) Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> tokenResponse = response.getBody();
                log.info("User successfully logged in. Access token obtained.");

                String refreshToken = (String) tokenResponse.get("refresh_token");
                if (refreshToken != null) {
                    log.info("Refresh token obtained. Length: {}, Expires in: {} seconds",
                            refreshToken.length(),
                            tokenResponse.get("refresh_expires_in"));
                } else {
                    log.warn("WARNING: No refresh_token in login response! Check Keycloak client configuration.");
                }

                UserRepresentation user = getUserByEmail(email);
                if (user != null) {
                    tokenResponse.put("userId", UUID.fromString(user.getId()));
                    tokenResponse.put("email", user.getEmail());
                }

                return tokenResponse;
            } else {
                log.error("Failed to login user. Status: {}", response.getStatusCode());
                throw new RuntimeException("Failed to login user. Invalid credentials or server error.");
            }
        } catch (HttpClientErrorException.Unauthorized e) {
            log.error("Unauthorized: Invalid email or password for user: {}", email);
            throw new RuntimeException("Invalid email or password", e);
        } catch (HttpClientErrorException.BadRequest e) {
            log.error("Bad request during login: {}", e.getResponseBodyAsString());
            throw new RuntimeException("Invalid login request: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Error during user login", e);
            throw new RuntimeException("Error during user login: " + e.getMessage(), e);
        }
    }

    public Map<String, Object> refreshToken(String refreshToken) {
        try {
            if (refreshToken == null || refreshToken.trim().isEmpty()) {
                throw new IllegalArgumentException("Refresh token cannot be null or empty");
            }

            String tokenUrl = String.format("%s/realms/%s/protocol/openid-connect/token",
                    serverUrl, realm);

            log.debug("Token URL: {}", tokenUrl);
            log.debug("Client ID: {}, Realm: {}", clientId, realm);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "refresh_token");
            body.add("client_id", clientId);
            body.add("client_secret", clientSecret);
            body.add("refresh_token", refreshToken);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

            @SuppressWarnings("unchecked")
            ResponseEntity<Map<String, Object>> response = restTemplate.postForEntity(
                    tokenUrl, request, (Class<Map<String, Object>>) (Class<?>) Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> tokenResponse = response.getBody();

                String newRefreshToken = (String) tokenResponse.get("refresh_token");
                if (newRefreshToken != null && !newRefreshToken.equals(refreshToken)) {
                    log.info("New refresh token issued (Refresh Token Rotation enabled). Old token is now invalid.");
                } else if (newRefreshToken == null) {
                    log.warn("No new refresh token in response. Using the same refresh token.");
                }

                String accessToken = (String) tokenResponse.get("access_token");
                if (accessToken != null) {
                    try {
                        String[] chunks = accessToken.split("\\.");
                        if (chunks.length >= 2) {
                            Base64.Decoder decoder = Base64.getUrlDecoder();
                            String payload = new String(decoder.decode(chunks[1]));

                            ObjectMapper objectMapper = new ObjectMapper();
                            @SuppressWarnings("unchecked")
                            Map<String, Object> payloadMap = objectMapper.readValue(payload, Map.class);

                            String userId = (String) payloadMap.get("sub");
                            String email = (String) payloadMap.get("email");

                            log.debug("Extracted from token - userId: {}, email: {}", userId, email);

                            if (userId != null) {
                                tokenResponse.put("userId", UUID.fromString(userId));
                            }
                            if (email != null) {
                                tokenResponse.put("email", email);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("Could not extract user information from access token: {}", e.getMessage());
                    }
                }

                return tokenResponse;
            } else {
                log.error("Failed to refresh token. Status: {}", response.getStatusCode());
                throw new RuntimeException("Failed to refresh token. Invalid refresh token or server error.");
            }
        } catch (HttpClientErrorException.Unauthorized e) {
            String errorMessage = parseKeycloakError(e.getResponseBodyAsString());
            log.error("Unauthorized: Invalid or expired refresh token. Details: {}", errorMessage);
            throw new IllegalArgumentException("Invalid or expired refresh token: " + errorMessage, e);
        } catch (Exception e) {
            log.error("Error during token refresh", e);
            throw new RuntimeException("Error during token refresh: " + e.getMessage(), e);
        }
    }

    private String parseKeycloakError(String responseBody) {
        if (responseBody == null || responseBody.isEmpty()) {
            return "Unknown error";
        }

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            @SuppressWarnings("unchecked")
            Map<String, Object> errorMap = objectMapper.readValue(responseBody, Map.class);

            String error = (String) errorMap.get("error");
            String errorDescription = (String) errorMap.get("error_description");

            if (errorDescription != null && !errorDescription.isEmpty()) {
                return errorDescription;
            } else if (error != null && !error.isEmpty()) {
                return error;
            } else {
                return responseBody;
            }
        } catch (Exception e) {
            log.warn("Could not parse Keycloak error response: {}", responseBody);
            return responseBody;
        }
    }
}

