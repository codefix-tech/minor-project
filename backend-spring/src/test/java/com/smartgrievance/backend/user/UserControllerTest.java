package com.smartgrievance.backend.user;

import com.smartgrievance.backend.config.AppProperties;
import com.smartgrievance.backend.config.SecurityConfig;
import com.smartgrievance.backend.model.UserDocument;
import com.smartgrievance.backend.repository.UserRepository;
import com.smartgrievance.backend.security.JwtAuthenticationFilter;
import com.smartgrievance.backend.security.JwtService;
import com.smartgrievance.backend.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
@EnableConfigurationProperties(AppProperties.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void getAndUpdateProfileSucceedsForAuthenticatedUser() throws Exception {
        UserDocument user = new UserDocument();
        user.setId("usr-cit-001");
        user.setPhoneNumber("+919876543210");
        user.setFullName("Taba Tadar");
        user.setDistrict("Papum Pare");
        user.setPrimaryRole("CITIZEN");
        user.setRoles(List.of("CITIZEN"));

        when(userRepository.findById("usr-cit-001")).thenReturn(Optional.of(user));
        when(userRepository.save(any(UserDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        String token = jwtService.generateAccessToken(new UserPrincipal(
                "usr-cit-001", "+919876543210", "CITIZEN", List.of("CITIZEN"), null, null, "Papum Pare"
        ));

        mockMvc.perform(get("/api/v1/users/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fullName").value("Taba Tadar"));

        mockMvc.perform(put("/api/v1/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Taba Updated\",\"district\":\"Itanagar Capital Complex\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fullName").value("Taba Updated"))
                .andExpect(jsonPath("$.data.district").value("Itanagar Capital Complex"));
    }
}
