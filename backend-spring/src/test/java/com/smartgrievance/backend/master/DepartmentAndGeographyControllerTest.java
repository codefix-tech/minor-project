package com.smartgrievance.backend.master;

import com.smartgrievance.backend.config.AppProperties;
import com.smartgrievance.backend.config.SecurityConfig;
import com.smartgrievance.backend.department.DepartmentController;
import com.smartgrievance.backend.geography.GeographyController;
import com.smartgrievance.backend.model.CategoryDocument;
import com.smartgrievance.backend.model.DepartmentDocument;
import com.smartgrievance.backend.model.DistrictDocument;
import com.smartgrievance.backend.model.WardDocument;
import com.smartgrievance.backend.repository.CategoryRepository;
import com.smartgrievance.backend.repository.DepartmentRepository;
import com.smartgrievance.backend.repository.DistrictRepository;
import com.smartgrievance.backend.repository.WardRepository;
import com.smartgrievance.backend.security.JwtAuthenticationFilter;
import com.smartgrievance.backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({DepartmentController.class, GeographyController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
@EnableConfigurationProperties(AppProperties.class)
class DepartmentAndGeographyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DepartmentRepository departmentRepository;

    @MockitoBean
    private CategoryRepository categoryRepository;

    @MockitoBean
    private DistrictRepository districtRepository;

    @MockitoBean
    private WardRepository wardRepository;

    @Test
    void departmentsAndReverseGeocodeReturnExpectedData() throws Exception {
        when(departmentRepository.findAll()).thenReturn(List.of(
                new DepartmentDocument("dept-roads", "ROADS", "Public Works Department (PWD Roads)", "1800-345-3603")
        ));
        when(categoryRepository.findAll()).thenReturn(List.of(
                new CategoryDocument("cat-roads-1", "dept-roads", "potholes", "Potholes & Damaged Road Surface", "MEDIUM", 72)
        ));
        when(districtRepository.findAll()).thenReturn(List.of(
                new DistrictDocument("dist-02", "DEHRADUN_MUNICIPAL", "Dehradun Municipal Corporation", "Clock Tower")
        ));
        when(wardRepository.findByDistrictId("dist-02")).thenReturn(List.of(
                new WardDocument("w-02", "dist-02", "Ward 02 - Clock Tower / Paltan Bazar")
        ));

        mockMvc.perform(get("/api/v1/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].code").value("ROADS"))
                .andExpect(jsonPath("$.data[0].categories[0].category_key").value("potholes"));

        mockMvc.perform(get("/api/v1/geography/districts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("DEHRADUN_MUNICIPAL"));

        mockMvc.perform(get("/api/v1/geography/wards").param("districtId", "dist-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].district_id").value("dist-02"));

        mockMvc.perform(get("/api/v1/geography/reverse-geocode")
                        .param("lat", "30.3256")
                        .param("lng", "78.0437"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.address").value("Clock Tower, Rajpur Road, Dehradun, Uttarakhand 248001"));
    }
}
