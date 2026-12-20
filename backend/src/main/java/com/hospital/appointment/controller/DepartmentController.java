package com.hospital.appointment.controller;

import com.hospital.appointment.dto.Dtos.DepartmentRequest;
import com.hospital.appointment.model.Department;
import com.hospital.appointment.repository.DepartmentRepository;
import com.hospital.appointment.security.Access;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentRepository departmentRepository;

    public DepartmentController(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @GetMapping
    public List<Department> getAll() {
        return departmentRepository.findAll();
    }

    @PostMapping
    public Department add(@RequestBody DepartmentRequest req, HttpServletRequest request) {
        Access.require(request, "ADMIN");

        if (req.name() == null || req.name().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Department name is required");
        }
        String name = req.name().trim();
        if (departmentRepository.existsByName(name)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This department already exists");
        }
        return departmentRepository.save(new Department(name));
    }
}
