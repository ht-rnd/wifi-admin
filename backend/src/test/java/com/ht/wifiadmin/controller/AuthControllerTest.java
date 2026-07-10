package com.ht.wifiadmin.controller;

import com.ht.wifiadmin.inf.config.SecurityConfig;
import com.ht.wifiadmin.model.dto.Role;
import com.ht.wifiadmin.model.jpa.UserEntity;
import com.ht.wifiadmin.repository.UserRepository;
import com.ht.wifiadmin.inf.web.filter.JwtAuthFilter;
import com.ht.wifiadmin.service.impl.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller-slice test for {@link AuthController} with the real {@link SecurityConfig} filter chain active.
 * Covers login success for both roles and the two failure modes (wrong password, unknown user), asserting the
 * generic 401 that never reveals whether the username exists.
 */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtService.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    private void givenUser(String username, String rawPassword, Role role) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
    }

    @Test
    void loginSucceedsForAdmin() throws Exception {
        givenUser("admin", "admin123", Role.ADMIN);

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"admin123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginSucceedsForViewer() throws Exception {
        givenUser("viewer", "viewer123", Role.VIEWER);

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"viewer","password":"viewer123"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("VIEWER"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginFailsWithWrongPassword() throws Exception {
        givenUser("admin", "admin123", Role.ADMIN);

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"wrong"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void loginFailsForUnknownUser() throws Exception {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"ghost","password":"whatever"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }
}
