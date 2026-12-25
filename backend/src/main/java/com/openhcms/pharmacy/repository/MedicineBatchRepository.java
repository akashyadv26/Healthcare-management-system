package com.openhcms.pharmacy.repository;

import com.openhcms.pharmacy.entity.MedicineBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicineBatchRepository extends JpaRepository<MedicineBatch, Long> {
    List<MedicineBatch> findAllByMedicineIdOrderByExpiryDateAsc(Long medicineId);
}
