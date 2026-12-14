
package net.javaguides.ems_backend.repository;

import net.javaguides.ems_backend.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AttendanceRepository
        extends JpaRepository<Attendance, Long> {

    @Query("""
        SELECT a
        FROM Attendance a
        WHERE a.employeeId IN (
            SELECT e.id
            FROM Employee e
            WHERE e.admin.id = :adminId
        )
        """)
    List<Attendance> findAllByOwnerAdminId(
            @Param("adminId") Long adminId
    );

    @Query("""
        SELECT a
        FROM Attendance a
        WHERE a.id = :attendanceId
          AND a.employeeId IN (
              SELECT e.id
              FROM Employee e
              WHERE e.admin.id = :adminId
          )
        """)
    Optional<Attendance> findByIdAndOwnerAdminId(
            @Param("attendanceId") Long attendanceId,
            @Param("adminId") Long adminId
    );
}
