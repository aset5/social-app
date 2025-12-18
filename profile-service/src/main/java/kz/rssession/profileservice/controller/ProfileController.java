package kz.rssession.profileservice.controller;

import kz.rssession.commons.dto.user.CreateProfileRequestDto;
import kz.rssession.commons.dto.user.ProfileDto;
import kz.rssession.commons.dto.user.UserProfileDto;
import kz.rssession.profileservice.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileDto createProfile(@RequestBody CreateProfileRequestDto request) {
        log.info("Creating profile for user {}", request.getUserId());
        return profileService.createProfile(request);
    }

    @GetMapping("/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public ProfileDto getProfile(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID userId) {
        UUID currentUserId = (jwt != null) ? UUID.fromString(jwt.getSubject()) : null;
        log.info("User {} requesting profile for user {}", currentUserId, userId);
        return profileService.getProfile(currentUserId, userId);
    }

    @GetMapping("/user/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public UserProfileDto getProfileByUserId(@PathVariable UUID userId) {
        log.info("Retrieving profile for user {}", userId);
        return profileService.getProfileByUserId(userId);
    }

    @GetMapping("/users")
    @ResponseStatus(HttpStatus.OK)
    public List<UserProfileDto> getProfilesByUserIds(@RequestParam("userIds") List<UUID> userIds) {
        log.info("Retrieving profiles for {} users", userIds.size());
        return profileService.getProfilesByUserIds(userIds);
    }

    @GetMapping("/{userId}/followers")
    @ResponseStatus(HttpStatus.OK)
    public List<kz.rssession.commons.dto.user.UserProfileListItemDto> getFollowers(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID userId) {
        UUID currentUserId = (jwt != null) ? UUID.fromString(jwt.getSubject()) : null;
        log.info("User {} requesting followers for user {}", currentUserId, userId);
        return profileService.getFollowers(currentUserId, userId);
    }

    @GetMapping("/{userId}/following")
    @ResponseStatus(HttpStatus.OK)
    public List<kz.rssession.commons.dto.user.UserProfileListItemDto> getFollowing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID userId) {
        UUID currentUserId = (jwt != null) ? UUID.fromString(jwt.getSubject()) : null;
        log.info("User {} requesting following list for user {}", currentUserId, userId);
        return profileService.getFollowing(currentUserId, userId);
    }

    @GetMapping("/{userId}/mutual-follows")
    @ResponseStatus(HttpStatus.OK)
    public List<kz.rssession.commons.dto.user.UserProfileListItemDto> getMutualFollows(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID userId) {
        UUID currentUserId = (jwt != null) ? UUID.fromString(jwt.getSubject()) : null;
        log.info("User {} requesting mutual follows for user {}", currentUserId, userId);
        return profileService.getMutualFollows(currentUserId, userId);
    }

    @GetMapping("/recommendations")
    @ResponseStatus(HttpStatus.OK)
    public List<kz.rssession.commons.dto.user.UserRecommendationDto> getRecommendations(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        if (jwt == null) {
            throw new IllegalArgumentException("Authentication required for recommendations");
        }
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        log.info("User {} requesting recommendations (limit: {})", currentUserId, limit);
        return profileService.getRecommendations(currentUserId, limit);
    }
}

