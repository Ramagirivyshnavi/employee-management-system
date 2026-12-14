
package net.javaguides.ems_backend.service.impl;

import lombok.AllArgsConstructor;
import net.javaguides.ems_backend.dto.DepartmentDto;
import net.javaguides.ems_backend.entity.Admin;
import net.javaguides.ems_backend.entity.Department;
import net.javaguides.ems_backend.exception.ResourceNotFoundException;
import net.javaguides.ems_backend.mapper.DepartmentMapper;
import net.javaguides.ems_backend.repository.AdminRepository;
import net.javaguides.ems_backend.repository.DepartmentRepository;
import net.javaguides.ems_backend.service.DepartmentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@AllArgsConstructor
@Transactional
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final AdminRepository adminRepository;

    private Admin getCurrentAdmin() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in to continue."
            );
        }

        return adminRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Admin account not found."
                ));
    }

    private Department getOwnedDepartment(Long departmentId, Long adminId) {
        return departmentRepository
                .findByIdAndAdmin_Id(departmentId, adminId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found with id: " + departmentId
                ));
    }

    @Override
    public DepartmentDto createDepartment(DepartmentDto departmentDto) {
        Admin admin = getCurrentAdmin();

        if (departmentDto.getDepartmentName() == null
                || departmentDto.getDepartmentName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Department name is required."
            );
        }

        String departmentName = departmentDto.getDepartmentName().trim();

        if (departmentRepository.existsByDepartmentNameAndAdmin_Id(
                departmentName, admin.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Department already exists in your workspace."
            );
        }

        Department department = DepartmentMapper.mapToDepartment(departmentDto);
        department.setId(null);
        department.setDepartmentName(departmentName);
        department.setAdmin(admin);

        Department savedDepartment = departmentRepository.save(department);
        return DepartmentMapper.mapToDepartmentDto(savedDepartment);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentDto getDepartmentById(Long departmentId) {
        Admin admin = getCurrentAdmin();

        Department department = getOwnedDepartment(
                departmentId, admin.getId()
        );

        return DepartmentMapper.mapToDepartmentDto(department);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentDto> getAllDepartments() {
        Admin admin = getCurrentAdmin();

        return departmentRepository.findAllByAdmin_Id(admin.getId())
                .stream()
                .map(DepartmentMapper::mapToDepartmentDto)
                .toList();
    }

    @Override
    public DepartmentDto updateDepartment(
            Long departmentId,
            DepartmentDto updatedDepartment
    ) {
        Admin admin = getCurrentAdmin();

        Department department = getOwnedDepartment(
                departmentId, admin.getId()
        );

        if (updatedDepartment.getDepartmentName() == null
                || updatedDepartment.getDepartmentName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Department name is required."
            );
        }

        String departmentName =
                updatedDepartment.getDepartmentName().trim();

        if (!department.getDepartmentName().equalsIgnoreCase(departmentName)
                && departmentRepository
                .existsByDepartmentNameAndIdNotAndAdmin_Id(
                        departmentName, departmentId, admin.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Department already exists in your workspace."
            );
        }

        department.setDepartmentName(departmentName);
        department.setDescription(updatedDepartment.getDescription());

        Department savedDepartment = departmentRepository.save(department);
        return DepartmentMapper.mapToDepartmentDto(savedDepartment);
    }

    @Override
    public void deleteDepartment(Long departmentId) {
        Admin admin = getCurrentAdmin();

        Department department = getOwnedDepartment(
                departmentId, admin.getId()
        );

        departmentRepository.delete(department);
    }
}


