
package net.javaguides.ems_backend.repository;

import net.javaguides.ems_backend.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    // Existing methods — kept temporarily for compatibility.
    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    // Account-scoped methods.
    List<Employee> findAllByAdmin_Id(Long adminId);

    Optional<Employee> findByIdAndAdmin_Id(Long id, Long adminId);

    boolean existsByEmailAndAdmin_Id(String email, Long adminId);

    boolean existsByEmailAndIdNotAndAdmin_Id(
            String email, Long id, Long adminId
    );
}
