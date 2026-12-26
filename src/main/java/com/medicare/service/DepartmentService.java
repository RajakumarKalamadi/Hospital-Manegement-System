
package com.medicare.service;

import com.medicare.entity.Department;
import com.medicare.repository.DepartmentRepository;

import org.springframework.stereotype.Service;
import java.util.List;
import com.medicare.exception.DuplicateResourceException;
import com.medicare.exception.ResourceNotFoundException;
import java.util.Optional;
@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    public Department createDepartment(Department department) {

        if (departmentRepository.existsByNameIgnoreCase(department.getName())) {
            throw new DuplicateResourceException("Department already exists!");
        }

        return departmentRepository.save(department);
    }

    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }
    public Department getDepartmentById(Long id) {

        return departmentRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Department not found with ID: " + id
                    )
                );
    }


    public Department updateDepartment(Long id, Department updatedDepartment) {

        Department existingDepartment = departmentRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Department not found with ID: " + id
                    )
                );

        if (departmentRepository.existsByNameIgnoreCase(updatedDepartment.getName())
                && !existingDepartment.getName()
                        .equalsIgnoreCase(updatedDepartment.getName())) {

            throw new DuplicateResourceException("Department already exists!");
        }

        existingDepartment.setName(updatedDepartment.getName());
        existingDepartment.setDescription(updatedDepartment.getDescription());

        return departmentRepository.save(existingDepartment);
    }


    public void deleteDepartment(Long id) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Department not found with ID: " + id
                    )
                );

        departmentRepository.delete(department);
    }


}
