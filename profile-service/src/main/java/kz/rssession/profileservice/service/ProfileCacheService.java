package kz.rssession.profileservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.rssession.commons.dto.user.UserProfileDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileCacheService {

    private static final String PROFILE_BY_USER_ID_KEY_PREFIX = "profile:user:";
    private static final String PROFILE_BY_USERNAME_KEY_PREFIX = "profile:username:";
    private static final long CACHE_TTL_HOURS = 6;

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public UserProfileDto getCachedProfileByUserId(UUID userId) {
        String key = PROFILE_BY_USER_ID_KEY_PREFIX + userId;
        Object value = redisTemplate.opsForValue().get(key);
        if (value != null) {
            try {
                return objectMapper.convertValue(value, UserProfileDto.class);
            } catch (Exception e) {
                log.warn("Failed to deserialize cached profile for user {}: {}", userId, e.getMessage());
                return null;
            }
        }
        return null;
    }


    public void cacheProfileByUserId(UUID userId, UserProfileDto profile) {
        String key = PROFILE_BY_USER_ID_KEY_PREFIX + userId;
        redisTemplate.opsForValue().set(key, profile, CACHE_TTL_HOURS, TimeUnit.HOURS);

        if (profile.getUsername() != null) {
            String usernameKey = PROFILE_BY_USERNAME_KEY_PREFIX + profile.getUsername().toLowerCase();
            redisTemplate.opsForValue().set(usernameKey, userId.toString(), CACHE_TTL_HOURS, TimeUnit.HOURS);
        }
        
        log.debug("Cached profile for user {}", userId);
    }

    public UUID getCachedUserIdByUsername(String username) {
        String key = PROFILE_BY_USERNAME_KEY_PREFIX + username.toLowerCase();
        Object value = redisTemplate.opsForValue().get(key);
        if (value != null) {
            try {
                return UUID.fromString(value.toString());
            } catch (Exception e) {
                log.warn("Failed to parse cached user ID for username {}: {}", username, e.getMessage());
                return null;
            }
        }
        return null;
    }

    public Map<UUID, UserProfileDto> getCachedProfilesByUserIds(List<UUID> userIds) {
        Map<UUID, UserProfileDto> result = new HashMap<>();
        
        for (UUID userId : userIds) {
            UserProfileDto profile = getCachedProfileByUserId(userId);
            if (profile != null) {
                result.put(userId, profile);
            }
        }
        
        return result;
    }

    public void cacheProfilesBatch(Map<UUID, UserProfileDto> profiles) {
        for (Map.Entry<UUID, UserProfileDto> entry : profiles.entrySet()) {
            cacheProfileByUserId(entry.getKey(), entry.getValue());
        }
        log.debug("Cached {} profiles in batch", profiles.size());
    }

    public void invalidateProfileByUserId(UUID userId) {
        String key = PROFILE_BY_USER_ID_KEY_PREFIX + userId;
        redisTemplate.delete(key);
        log.debug("Invalidated cache for user {}", userId);
    }

    public void invalidateProfileByUsername(String username) {
        String key = PROFILE_BY_USERNAME_KEY_PREFIX + username.toLowerCase();
        redisTemplate.delete(key);
        log.debug("Invalidated cache for username {}", username);
    }

    public void invalidateAllProfileCaches(UUID userId, String username) {
        invalidateProfileByUserId(userId);
        if (username != null) {
            invalidateProfileByUsername(username);
        }
    }
}

