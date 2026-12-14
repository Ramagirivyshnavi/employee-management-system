
package net.javaguides.ems_backend.service.impl;

import net.javaguides.ems_backend.dto.AttendanceDto;
import net.javaguides.ems_backend.entity.Admin;
import net.javaguides.ems_backend.entity.Attendance;
import net.javaguides.ems_backend.exception.ResourceNotFoundException;
import net.javaguides.ems_backend.mapper.AttendanceMapper;
import net.javaguides.ems_backend.repository.AdminRepository;
import net.javaguides.ems_backend.repository.AttendanceRepository;
import net.javaguides.ems_backend.repository.EmployeeRepository;
import net.javaguides.ems_backend.service.AttendanceService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final AdminRepository adminRepository;

    public AttendanceServiceImpl(
            AttendanceRepository attendanceRepository,
            EmployeeRepository employeeRepository,
            AdminRepository adminRepository
    ) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
        this.adminRepository = adminRepository;
    }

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

    private Attendance getOwnedAttendance(Long attendanceId, Long adminId) {
        return attendanceRepository
                .findByIdAndOwnerAdminId(attendanceId, adminId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Attendance not found with id: " + attendanceId
                ));
    }

    private void validateAttendance(AttendanceDto dto, Long adminId) {
        if (dto.getEmployeeId() == null || dto.getEmployeeId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid employee ID is required."
            );
        }

        if (!employeeRepository.findByIdAndAdmin_Id(
                dto.getEmployeeId(), adminId).isPresent()) {
            // Do not reveal whether another admin owns this employee.
            throw new ResourceNotFoundException(
                    "Employee not found with id: " + dto.getEmployeeId()
            );
        }

        if (dto.getAttendanceDate() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attendance date is required."
            );
        }

        if (dto.getStatus() == null
                || !(dto.getStatus().equals("Present")
                || dto.getStatus().equals("Absent"))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status must be Present or Absent."
            );
        }

        if (dto.getCheckIn() != null
                && dto.getCheckOut() != null
                && dto.getCheckOut().isBefore(dto.getCheckIn())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Check-out time cannot be before check-in time."
            );
        }
    }

    @Override
    public AttendanceDto createAttendance(AttendanceDto attendanceDto) {
        Admin admin = getCurrentAdmin();

        validateAttendance(attendanceDto, admin.getId());

        Attendance attendance = AttendanceMapper.mapToAttendance(attendanceDto);
        attendance.setId(null);

        try {
            Attendance savedAttendance = attendanceRepository.save(attendance);
            return AttendanceMapper.mapToAttendanceDto(savedAttendance);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Attendance already exists for this employee on this date."
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceDto getAttendanceById(Long id) {
        Admin admin = getCurrentAdmin();

        Attendance attendance = getOwnedAttendance(id, admin.getId());
        return AttendanceMapper.mapToAttendanceDto(attendance);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceDto> getAllAttendance() {
        Admin admin = getCurrentAdmin();

        return attendanceRepository.findAllByOwnerAdminId(admin.getId())
                .stream()
                .map(AttendanceMapper::mapToAttendanceDto)
                .toList();
    }

    @Override
    public AttendanceDto updateAttendance(
            Long id,
            AttendanceDto attendanceDto
    ) {
        Admin admin = getCurrentAdmin();

        Attendance existingAttendance =
                getOwnedAttendance(id, admin.getId());

        // Also verify that the replacement employee belongs to this admin.
        validateAttendance(attendanceDto, admin.getId());

        existingAttendance.setEmployeeId(attendanceDto.getEmployeeId());
        existingAttendance.setAttendanceDate(attendanceDto.getAttendanceDate());
        existingAttendance.setCheckIn(attendanceDto.getCheckIn());
        existingAttendance.setCheckOut(attendanceDto.getCheckOut());
        existingAttendance.setStatus(attendanceDto.getStatus());

        try {
            Attendance updatedAttendance =
                    attendanceRepository.save(existingAttendance);

            return AttendanceMapper.mapToAttendanceDto(updatedAttendance);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Attendance already exists for this employee on this date."
            );
        }
    }

    @Override
    public void deleteAttendance(Long id) {
        Admin admin = getCurrentAdmin();

        Attendance attendance = getOwnedAttendance(id, admin.getId());
        attendanceRepository.delete(attendance);
    }
}


