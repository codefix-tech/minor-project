package com.smartgrievance.backend.department;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.model.CategoryDocument;
import com.smartgrievance.backend.model.DepartmentDocument;
import com.smartgrievance.backend.repository.CategoryRepository;
import com.smartgrievance.backend.repository.DepartmentRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;

    public DepartmentController(
            DepartmentRepository departmentRepository,
            CategoryRepository categoryRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> listDepartments(HttpServletRequest req) {
        List<DepartmentDocument> departments = departmentRepository.findAll();
        List<CategoryDocument> allCategories = categoryRepository.findAll();

        List<Map<String, Object>> result = departments.stream().map(dept -> {
            List<CategoryDocument> cats = allCategories.stream()
                    .filter(c -> dept.getId().equals(c.getDepartmentId()))
                    .toList();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", dept.getId());
            map.put("code", dept.getCode());
            map.put("name", dept.getName());
            map.put("helpline", dept.getHelpline());
            map.put("categories", cats);
            return map;
        }).toList();

        return ResponseEntity.ok(ApiResponse.success(
                result, "Departments retrieved successfully", req.getRequestURI()
        ));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CategoryDocument>>> listCategories(
            @RequestParam(required = false) String departmentId,
            HttpServletRequest req
    ) {
        List<CategoryDocument> categories = (departmentId != null && !departmentId.isBlank())
                ? categoryRepository.findByDepartmentId(departmentId)
                : categoryRepository.findAll();

        return ResponseEntity.ok(ApiResponse.success(
                categories, "Categories retrieved", req.getRequestURI()
        ));
    }
}
