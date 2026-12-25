package com.openhcms.pharmacy.repository;

import com.openhcms.pharmacy.entity.PharmacyTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PharmacyTransactionRepository extends JpaRepository<PharmacyTransaction, Long> {
    List<PharmacyTransaction> findAllByOrganizationIdOrderByCreatedAtDesc(Long orgId);
}
