package com.openhcms.pricing.repository;

import com.openhcms.pricing.entity.PricingHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PricingHistoryRepository extends JpaRepository<PricingHistory, Long> {
    List<PricingHistory> findAllByPricingIdOrderByChangedAtDescIdDesc(Long pricingId);
}
