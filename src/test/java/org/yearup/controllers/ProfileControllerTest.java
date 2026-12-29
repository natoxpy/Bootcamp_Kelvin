package org.yearup.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.yearup.models.Profile;
import org.yearup.models.User;
import org.yearup.repository.ProfileRepository;
import org.yearup.repository.UserRepository;
import org.yearup.security.JwtAccessDeniedHandler;
import org.yearup.security.JwtAuthenticationEntryPoint;
import org.yearup.security.WebSecurityConfig;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProfileController.class)
@Import({WebSecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class,
        ProfileService.class, UserService.class})
class ProfileControllerTest
{
    private static final int USER_ID = 7;

    // names another user's id on purpose
    private static final String BODY = """
            {"userId":1,"firstName":"Test","lastName":"User","phone":"555-123-4567","email":"test@example.com",
             "address":"123 Test Street","city":"Test City","state":"TX","zip":"12345"}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfileRepository profileRepository;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TokenProvider tokenProvider;

    @BeforeEach
    public void setUp()
    {
        when(userRepository.findByUsername("someone")).thenReturn(new User(USER_ID, "someone", "", "ROLE_USER"));
    }

    @Test
    public void getProfile_shouldReturn_theUsersProfile() throws Exception
    {
        when(profileRepository.findById(USER_ID)).thenReturn(Optional.of(new Profile(USER_ID, "Joe", "Joesephus",
                "800-555-1234", "joe@email.com", "789 Oak Avenue", "Dallas", "TX", "75051")));

        mockMvc.perform(loggedIn(get("/profile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(USER_ID))
                .andExpect(jsonPath("$.firstName").value("Joe"))
                .andExpect(jsonPath("$.zip").value("75051"));
    }

    @Test
    public void getProfile_shouldReturn404_whenThereIsNone() throws Exception
    {
        mockMvc.perform(loggedIn(get("/profile")))
                .andExpect(status().isNotFound());
    }

    @Test
    public void updateProfile_shouldSave_onlyTheUsersOwnProfile() throws Exception
    {
        when(profileRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        mockMvc.perform(loggedIn(put("/profile")).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(USER_ID))
                .andExpect(jsonPath("$.firstName").value("Test"))
                .andExpect(jsonPath("$.address").value("123 Test Street"));

        verify(profileRepository).save(argThat(p -> p.getUserId() == USER_ID));
    }

    @Test
    public void everything_shouldReturn401_whenLoggedOut() throws Exception
    {
        mockMvc.perform(get("/profile")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/profile").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());

        verify(profileRepository, never()).save(any());
    }

    private MockHttpServletRequestBuilder loggedIn(MockHttpServletRequestBuilder request)
    {
        when(tokenProvider.validateToken("token")).thenReturn(true);
        when(tokenProvider.getAuthentication("token")).thenReturn(new UsernamePasswordAuthenticationToken(
                "someone", null, AuthorityUtils.createAuthorityList("ROLE_USER")));

        return request.header("Authorization", "Bearer token").contentType(MediaType.APPLICATION_JSON);
    }
}
