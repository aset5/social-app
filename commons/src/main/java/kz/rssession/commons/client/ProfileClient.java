package kz.rssession.commons.client;

import kz.rssession.commons.dto.profile.CreateProfileRequestDto;
import kz.rssession.commons.dto.profile.ProfileResponseDto;
import kz.rssession.commons.dto.profile.UpdateProfileRequestDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@FeignClient(
        name = "profile-service",
        url = "${services.profile.url:http://localhost:8082}",
        path = "/api/profiles"
)
public interface ProfileClient {

    @PostMapping
    ProfileResponseDto createProfile(@RequestBody CreateProfileRequestDto request);

    @GetMapping("/{profileId}")
    ProfileResponseDto getProfileById(@PathVariable UUID profileId);

    @GetMapping("/user/{userId}")
    ProfileResponseDto getProfileByUserId(@PathVariable UUID userId);

    @GetMapping("/username/{username}")
    ProfileResponseDto getProfileByUsername(@PathVariable String username);

    @PutMapping("/user/{userId}")
    ProfileResponseDto updateProfile(@PathVariable UUID userId, @RequestBody UpdateProfileRequestDto request);

    @DeleteMapping("/user/{userId}")
    void deleteProfile(@PathVariable UUID userId);
}

