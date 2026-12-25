package com.openhcms.billing.repository;

import com.openhcms.billing.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    @Query("SELECT DISTINCT i FROM Invoice i LEFT JOIN FETCH i.items JOIN FETCH i.patient JOIN FETCH i.branch WHERE i.organization.id = :orgId ORDER BY i.issuedAt DESC")
    List<Invoice> findAllDetailedByOrgId(@Param("orgId") Long orgId);

    @Query("SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i WHERE i.organization.id = :orgId AND i.status <> 'CANCELLED'")
    BigDecimal sumTotalRevenueByOrgId(@Param("orgId") Long orgId);

    @Query("SELECT COALESCE(SUM(i.balanceAmount), 0) FROM Invoice i WHERE i.organization.id = :orgId AND i.status IN ('ISSUED', 'PARTIALLY_PAID')")
    BigDecimal sumPendingBalanceByOrgId(@Param("orgId") Long orgId);
}
