
package net.javaguides.ems_backend.service.impl;

import lombok.AllArgsConstructor;
import net.javaguides.ems_backend.dto.EmployeeDto;
import net.javaguides.ems_backend.entity.Admin;
import net.javaguides.ems_backend.entity.Employee;
import net.javaguides.ems_backend.exception.ResourceNotFoundException;
import net.javaguides.ems_backend.mapper.EmployeeMapper;
import net.javaguides.ems_backend.repository.AdminRepository;
import net.javaguides.ems_backend.repository.EmployeeRepository;
import net.javaguides.ems_backend.service.EmployeeService;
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
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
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

    private Employee getOwnedEmployee(Long employeeId, Long adminId) {
        return employeeRepository.findByIdAndAdmin_Id(employeeId, adminId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + employeeId
                ));
    }

    @Override
    public EmployeeDto createEmployee(EmployeeDto employeeDto) {
        Admin admin = getCurrentAdmin();

        if (employeeRepository.existsByEmailAndAdmin_Id(
                employeeDto.getEmail(), admin.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists in your workspace."
            );
        }

        Employee employee = EmployeeMapper.mapToEmployee(employeeDto);

        // Never accept ownership from the frontend.
        employee.setId(null);
        employee.setAdmin(admin);

        Employee savedEmployee = employeeRepository.save(employee);
        return EmployeeMapper.mapToEmployeeDto(savedEmployee);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeDto getEmployeeById(Long employeeId) {
        Admin admin = getCurrentAdmin();

        Employee employee = getOwnedEmployee(
                employeeId, admin.getId()
        );

        return EmployeeMapper.mapToEmployeeDto(employee);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeDto> getAllEmployees() {
        Admin admin = getCurrentAdmin();

        return employeeRepository.findAllByAdmin_Id(admin.getId())
                .stream()
                .map(EmployeeMapper::mapToEmployeeDto)
                .toList();
    }

    @Override
    public EmployeeDto updateEmployee(
            Long employeeId,
            EmployeeDto updatedEmployee
    ) {
        Admin admin = getCurrentAdmin();

        Employee employee = getOwnedEmployee(
                employeeId, admin.getId()
        );

        if (employeeRepository.existsByEmailAndIdNotAndAdmin_Id(
                updatedEmployee.getEmail(),
                employeeId,
                admin.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists in your workspace."
            );
        }

        employee.setFirstName(updatedEmployee.getFirstName());
        employee.setLastName(updatedEmployee.getLastName());
        employee.setEmail(updatedEmployee.getEmail());
        employee.setDepartment(updatedEmployee.getDepartment());
        employee.setDesignation(updatedEmployee.getDesignation());

        Employee savedEmployee = employeeRepository.save(employee);
        return EmployeeMapper.mapToEmployeeDto(savedEmployee);
    }

    @Override
    public void deleteEmployee(Long employeeId) {
        Admin admin = getCurrentAdmin();

        Employee employee = getOwnedEmployee(
                employeeId, admin.getId()
        );

        employeeRepository.delete(employee);
    }
}


