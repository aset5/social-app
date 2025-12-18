package kz.rssession.commons.client;

import kz.rssession.commons.dto.user.CreateProfileRequestDto;
import kz.rssession.commons.dto.user.UserProfileDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@FeignClient(
        name = "profile-service",
        url = "${services.profile.url:http://localhost:8082}",
        path = "/api/profiles"
)
public interface ProfileClient {

    @PostMapping
    UserProfileDto createProfile(@RequestBody CreateProfileRequestDto request);

    @GetMapping("/user/{userId}")
    UserProfileDto getProfileByUserId(@PathVariable UUID userId);

    @GetMapping("/users")
    List<UserProfileDto> getProfilesByUserIds(@RequestParam("userIds") List<UUID> userIds);
}

