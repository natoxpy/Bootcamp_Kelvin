package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Profile;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import java.security.Principal;

@RestController
@RequestMapping("profile")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class ProfileController
{
    private final ProfileService profileService;
    private final UserService userService;

    public ProfileController(ProfileService profileService, UserService userService)
    {
        this.profileService = profileService;
        this.userService = userService;
    }

    @GetMapping
    public Profile getProfile(Principal principal)
    {
        Profile profile = profileService.getByUserId(getUserId(principal));

        if (profile == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        return profile;
    }

    // the user id comes from the token, so users can only change their own profile
    @PutMapping
    public Profile updateProfile(@RequestBody Profile profile, Principal principal)
    {
        return profileService.update(getUserId(principal), profile);
    }

    private int getUserId(Principal principal)
    {
        return userService.getByUserName(principal.getName()).getId();
    }
}
