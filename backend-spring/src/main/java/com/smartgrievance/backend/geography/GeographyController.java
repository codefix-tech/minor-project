package com.smartgrievance.backend.geography;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.common.exception.ApiException;
import com.smartgrievance.backend.model.DistrictDocument;
import com.smartgrievance.backend.model.WardDocument;
import com.smartgrievance.backend.repository.DistrictRepository;
import com.smartgrievance.backend.repository.WardRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/geography")
public class GeographyController {

    private final DistrictRepository districtRepository;
    private final WardRepository wardRepository;

    public GeographyController(
            DistrictRepository districtRepository,
            WardRepository wardRepository
    ) {
        this.districtRepository = districtRepository;
        this.wardRepository = wardRepository;
    }

    @GetMapping("/districts")
    public ResponseEntity<ApiResponse<List<DistrictDocument>>> listDistricts(HttpServletRequest req) {
        return ResponseEntity.ok(ApiResponse.success(
                districtRepository.findAll(), "Districts retrieved", req.getRequestURI()
        ));
    }

    @GetMapping("/wards")
    public ResponseEntity<ApiResponse<List<WardDocument>>> listWards(
            @RequestParam(required = false) String districtId,
            HttpServletRequest req
    ) {
        List<WardDocument> wards = (districtId != null && !districtId.isBlank())
                ? wardRepository.findByDistrictId(districtId)
                : wardRepository.findAll();

        return ResponseEntity.ok(ApiResponse.success(
                wards, "Wards retrieved", req.getRequestURI()
        ));
    }

    @GetMapping("/reverse-geocode")
    public ResponseEntity<ApiResponse<Map<String, Object>>> reverseGeocode(
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            HttpServletRequest req
    ) {
        if (lat == null || lng == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Latitude and longitude are required");
        }

        String address = "Dehradun, Uttarakhand 248001";
        String district = "Dehradun";
        String ward = "Ward 02 - Clock Tower / Paltan Bazar";

        if (Math.abs(lat - 30.3256) < 0.015 && Math.abs(lng - 78.0437) < 0.015) {
            address = "Clock Tower, Rajpur Road, Dehradun, Uttarakhand 248001";
            ward = "Ward 02 - Clock Tower / Paltan Bazar";
        } else if (Math.abs(lat - 30.3650) < 0.025 && Math.abs(lng - 78.0700) < 0.025) {
            address = "Rajpur Road, Jakhan, Dehradun, Uttarakhand 248001";
            ward = "Ward 01 - Rajpur Road / Jakhan";
        } else if (Math.abs(lat - 30.2689) < 0.025 && Math.abs(lng - 78.0074) < 0.025) {
            address = "ISBT Crossing, Clement Town, Dehradun, Uttarakhand 248002";
            ward = "Ward 04 - Clement Town / ISBT";
        } else if (Math.abs(lat - 30.3340) < 0.025 && Math.abs(lng - 78.0120) < 0.025) {
            address = "Ballupur Chowk, GMS Road, Dehradun, Uttarakhand 248001";
            ward = "Ward 03 - Ballupur / GMS Road";
        } else if (Math.abs(lat - 30.3165) < 0.06 && Math.abs(lng - 78.0322) < 0.06) {
            address = "Dehradun Municipal Area, Dehradun, Uttarakhand 248001";
            ward = "Ward 02 - Clock Tower / Paltan Bazar";
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("latitude", lat);
        result.put("longitude", lng);
        result.put("address", address);
        result.put("district", district);
        result.put("ward", ward);
        result.put("state", "Uttarakhand");

        return ResponseEntity.ok(ApiResponse.success(
                result, "Reverse geocoded location", req.getRequestURI()
        ));
    }
}
