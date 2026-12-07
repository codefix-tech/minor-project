package com.smartgrievance.backend.config;

import com.smartgrievance.backend.model.CategoryDocument;
import com.smartgrievance.backend.model.DepartmentDocument;
import com.smartgrievance.backend.model.DistrictDocument;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.model.UserDocument;
import com.smartgrievance.backend.model.WardDocument;
import com.smartgrievance.backend.repository.CategoryRepository;
import com.smartgrievance.backend.repository.DepartmentRepository;
import com.smartgrievance.backend.repository.DistrictRepository;
import com.smartgrievance.backend.repository.GrievanceRepository;
import com.smartgrievance.backend.repository.UserRepository;
import com.smartgrievance.backend.repository.WardRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Seeds initial master data (departments, categories, districts, wards, and demo users)
 * into MongoDB if the collections are empty.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;
    private final DistrictRepository districtRepository;
    private final WardRepository wardRepository;
    private final GrievanceRepository grievanceRepository;

    public DataSeeder(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            CategoryRepository categoryRepository,
            DistrictRepository districtRepository,
            WardRepository wardRepository,
            GrievanceRepository grievanceRepository
    ) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.districtRepository = districtRepository;
        this.wardRepository = wardRepository;
        this.grievanceRepository = grievanceRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedDepartments();
        seedCategories();
        seedDistricts();
        seedWards();
        seedUsers();
        seedSampleGrievance();
    }

    private void seedDepartments() {
        if (departmentRepository.count() > 0) return;
        departmentRepository.saveAll(List.of(
                new DepartmentDocument("dept-water", "WATER_SUPPLY", "Public Health Engineering & Water Supply", "1800-345-3601"),
                new DepartmentDocument("dept-elec", "ELECTRICITY", "Department of Power & Energy", "1800-345-3602"),
                new DepartmentDocument("dept-roads", "ROADS", "Public Works Department (PWD Roads)", "1800-345-3603"),
                new DepartmentDocument("dept-sanitation", "SANITATION", "Urban Local Bodies & Sanitation", "1800-345-3604"),
                new DepartmentDocument("dept-edu", "EDUCATION", "Department of School Education", "1800-345-3605"),
                new DepartmentDocument("dept-health", "HEALTHCARE", "Health & Family Welfare Services", "1800-345-3606"),
                new DepartmentDocument("dept-other", "OTHER_SERVICES", "General Civic Services & Administration", "1800-345-3607")
        ));
    }

    private void seedCategories() {
        if (categoryRepository.count() > 0) return;
        categoryRepository.saveAll(List.of(
                new CategoryDocument("cat-roads-1", "dept-roads", "potholes", "Potholes & Damaged Road Surface", "MEDIUM", 72),
                new CategoryDocument("cat-roads-2", "dept-roads", "broken_footpath", "Broken Footpath & Drain Cover", "MEDIUM", 72),
                new CategoryDocument("cat-water-1", "dept-water", "water_leakage", "Water Leakage & Pipeline Damage", "HIGH", 48),
                new CategoryDocument("cat-water-2", "dept-water", "low_water_pressure", "Low Water Pressure / No Supply", "HIGH", 48),
                new CategoryDocument("cat-elec-1", "dept-elec", "power_outage", "Frequent Power Outage / Blackout", "HIGH", 48),
                new CategoryDocument("cat-elec-2", "dept-elec", "damaged_pole_wire", "Exposed Electrical Wire / Broken Pole", "CRITICAL", 24),
                new CategoryDocument("cat-san-1", "dept-sanitation", "garbage_overflow", "Overflowing Garbage Bin / Open Dump", "MEDIUM", 48)
        ));
    }

    private void seedDistricts() {
        boolean hasLegacyItanagar = districtRepository.findById("dist-01")
                .map(d -> "PAPUM_PARE".equals(d.getCode()))
                .orElse(false);
        if (districtRepository.count() > 0 && !hasLegacyItanagar) return;
        if (hasLegacyItanagar) {
            districtRepository.deleteAll();
            wardRepository.deleteAll();
        }
        districtRepository.saveAll(List.of(
                new DistrictDocument("dist-01", "DEHRADUN", "Dehradun", "Dehradun"),
                new DistrictDocument("dist-02", "DEHRADUN_MUNICIPAL", "Dehradun Municipal Corporation", "Clock Tower"),
                new DistrictDocument("dist-03", "RISHIKESH", "Rishikesh", "Rishikesh"),
                new DistrictDocument("dist-04", "MUSSOORIE", "Mussoorie", "Mussoorie")
        ));
    }

    private void seedWards() {
        if (wardRepository.count() > 0) return;
        wardRepository.saveAll(List.of(
                new WardDocument("w-01", "dist-02", "Ward 01 - Rajpur Road / Jakhan"),
                new WardDocument("w-02", "dist-02", "Ward 02 - Clock Tower / Paltan Bazar"),
                new WardDocument("w-03", "dist-02", "Ward 03 - Ballupur / GMS Road"),
                new WardDocument("w-04", "dist-02", "Ward 04 - Clement Town / ISBT"),
                new WardDocument("w-05", "dist-02", "Ward 05 - Sahastradhara Road / IT Park")
        ));
    }

    private void seedUsers() {
        boolean hasLegacyUser = userRepository.findById("usr-cit-001")
                .map(u -> "Papum Pare".equals(u.getDistrict()))
                .orElse(false);
        if (userRepository.count() > 0 && !hasLegacyUser) return;
        if (hasLegacyUser) {
            userRepository.deleteAll();
        }
        Instant now = Instant.now();

        UserDocument citizen = new UserDocument();
        citizen.setId("usr-cit-001");
        citizen.setPhoneNumber("+919876543210");
        citizen.setFullName("Aarav Rawat");
        citizen.setEmail("aarav.rawat@dehradun.uk.gov.in");
        citizen.setDistrict("Dehradun");
        citizen.setPrimaryRole("CITIZEN");
        citizen.setRoles(List.of("CITIZEN"));
        citizen.setCreatedAt(now);

        UserDocument officerRoads = new UserDocument();
        officerRoads.setId("usr-off-001");
        officerRoads.setPhoneNumber("+919436000001");
        officerRoads.setFullName("Rohan Negi (JE PWD Dehradun)");
        officerRoads.setEmail("rohan.pwd@uk.gov.in");
        officerRoads.setDistrict("Dehradun");
        officerRoads.setPrimaryRole("DEPARTMENT_OFFICER");
        officerRoads.setRoles(List.of("DEPARTMENT_OFFICER"));
        officerRoads.setDepartmentId("dept-roads");
        officerRoads.setJurisdictionId("jur-dehradun-01");
        officerRoads.setCreatedAt(now);

        UserDocument officerWater = new UserDocument();
        officerWater.setId("usr-off-002");
        officerWater.setPhoneNumber("+919436000002");
        officerWater.setFullName("Meera Bisht (JE Jal Sansthan)");
        officerWater.setEmail("meera.jal@uk.gov.in");
        officerWater.setDistrict("Dehradun");
        officerWater.setPrimaryRole("DEPARTMENT_OFFICER");
        officerWater.setRoles(List.of("DEPARTMENT_OFFICER"));
        officerWater.setDepartmentId("dept-water");
        officerWater.setJurisdictionId("jur-dehradun-01");
        officerWater.setCreatedAt(now);

        UserDocument seniorOfficer = new UserDocument();
        seniorOfficer.setId("usr-snr-001");
        seniorOfficer.setPhoneNumber("+919436000003");
        seniorOfficer.setFullName("Vikram Joshi (SDM Dehradun)");
        seniorOfficer.setEmail("vikram.sdm@uk.gov.in");
        seniorOfficer.setDistrict("Dehradun");
        seniorOfficer.setPrimaryRole("SENIOR_OFFICER");
        seniorOfficer.setRoles(List.of("SENIOR_OFFICER"));
        seniorOfficer.setJurisdictionId("jur-dehradun-01");
        seniorOfficer.setCreatedAt(now);

        UserDocument admin = new UserDocument();
        admin.setId("usr-adm-001");
        admin.setPhoneNumber("+919436000004");
        admin.setFullName("District Magistrate Admin");
        admin.setEmail("admin.dm@dehradun.uk.gov.in");
        admin.setDistrict("Dehradun");
        admin.setPrimaryRole("ADMINISTRATOR");
        admin.setRoles(List.of("ADMINISTRATOR"));
        admin.setCreatedAt(now);

        userRepository.saveAll(List.of(citizen, officerRoads, officerWater, seniorOfficer, admin));
    }

    private void seedSampleGrievance() {
        boolean hasLegacySample = grievanceRepository.findById("grv-101")
                .map(g -> "jur-itanagar-01".equals(g.getJurisdictionId()))
                .orElse(false);
        if (grievanceRepository.count() > 0 && !hasLegacySample) return;
        Instant now = Instant.now();

        GrievanceDocument g = new GrievanceDocument();
        g.setId("grv-101");
        g.setReferenceNumber("GRV-2026-0101");
        g.setCitizenId("usr-cit-001");
        g.setUserPhone("+919876543210");
        g.setDepartmentId("dept-roads");
        g.setCategoryId("cat-roads-1");
        g.setCategory("Potholes & Damaged Road Surface");
        g.setTitle("Deep potholes near Clock Tower Chowk");
        g.setDescription("Multiple deep potholes causing waterlogging and traffic congestion near Clock Tower.");
        g.setLocationAddress("Clock Tower, Rajpur Road, Dehradun, Uttarakhand");
        g.setLatitude(30.3256);
        g.setLongitude(78.0437);
        g.setDistrictId("dist-02");
        g.setJurisdictionId("jur-dehradun-01");
        g.setStatus("SUBMITTED");
        g.setPriority("MEDIUM");
        g.setSlaDeadline(now.plusSeconds(72 * 3600L));
        g.setTimeline(List.of(
                new GrievanceDocument.TimelineEvent(
                        "Grievance Submitted",
                        "Just now",
                        "Successfully registered with reference number GRV-2026-0101",
                        true
                )
        ));
        g.setCreatedAt(now);
        g.setUpdatedAt(now);

        grievanceRepository.save(g);
    }
}
