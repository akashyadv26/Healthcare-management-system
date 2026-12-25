package com.openhcms.payment.repository;

import com.openhcms.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findAllByInvoiceIdOrderByPaidAtDesc(Long invoiceId);
    List<Payment> findAllByOrganizationIdOrderByPaidAtDesc(Long orgId);
}
