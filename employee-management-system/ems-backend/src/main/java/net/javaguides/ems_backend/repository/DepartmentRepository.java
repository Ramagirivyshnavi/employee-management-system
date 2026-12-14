
package net.javaguides.ems_backend.repository;

import net.javaguides.ems_backend.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    // Existing method — kept temporarily for compatibility.
    boolean existsByDepartmentName(String departmentName);

    // Account-scoped methods.
    List<Department> findAllByAdmin_Id(Long adminId);

    Optional<Department> findByIdAndAdmin_Id(Long id, Long adminId);

    boolean existsByDepartmentNameAndAdmin_Id(
            String departmentName, Long adminId
    );

    boolean existsByDepartmentNameAndIdNotAndAdmin_Id(
            String departmentName, Long id, Long adminId
    );
}

