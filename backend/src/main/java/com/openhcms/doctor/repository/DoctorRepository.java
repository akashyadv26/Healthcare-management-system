package com.openhcms.doctor.repository;

import com.openhcms.doctor.entity.Doctor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    List<Doctor> findAllByOrganizationIdAndDeletedAtIsNullOrderByFullNameAsc(Long organizationId);
    List<Doctor> findAllByOrganizationIdAndActiveTrueAndDeletedAtIsNullOrderByFullNameAsc(Long organizationId);
    long countByOrganizationIdAndActiveTrueAndDeletedAtIsNull(Long organizationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Doctor d WHERE d.id = :id AND d.deletedAt IS NULL")
    Optional<Doctor> findByIdForUpdate(@Param("id") Long id);
}
