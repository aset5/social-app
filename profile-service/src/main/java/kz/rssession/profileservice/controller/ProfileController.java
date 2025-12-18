package kz.rssession.profileservice.controller;

import kz.rssession.commons.dto.profile.CreateProfileRequestDto;
import kz.rssession.commons.dto.profile.ProfileResponseDto;
import kz.rssession.commons.dto.profile.UpdateProfileRequestDto;
import kz.rssession.profileservice.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProfileResponseDto createProfile(@RequestBody CreateProfileRequestDto request) {
        return profileService.createProfile(request);
    }

    @GetMapping("/{profileId}")
    public ProfileResponseDto getProfileById(@PathVariable UUID profileId) {
        return profileService.getProfileById(profileId);
    }

    @GetMapping("/user/{userId}")
    public ProfileResponseDto getProfileByUserId(@PathVariable UUID userId) {
        return profileService.getProfileByUserId(userId);
    }

    @GetMapping("/username/{username}")
    public ProfileResponseDto getProfileByUsername(@PathVariable String username) {
        return profileService.getProfileByUsername(username);
    }

    @PutMapping("/user/{userId}")
    public ProfileResponseDto updateProfile(
            @PathVariable UUID userId,
            @RequestBody UpdateProfileRequestDto request
    ) {
        return profileService.updateProfile(userId, request);
    }

    @DeleteMapping("/user/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProfile(@PathVariable UUID userId) {
        profileService.deleteProfile(userId);
    }
}

