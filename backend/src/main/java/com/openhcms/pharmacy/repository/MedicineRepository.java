package com.openhcms.pharmacy.repository;

import com.openhcms.pharmacy.entity.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {
    List<Medicine> findAllByOrganizationIdOrderByNameAsc(Long orgId);
    boolean existsByOrganizationIdAndCode(Long orgId, String code);
}
