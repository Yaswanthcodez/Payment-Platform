package com.yash.paymentplatform.payment;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.transaction.Transactional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
Optional<Payment> findByMerchant_IdAndIdempotencyKey(Long merchantId, String idempotencyKey);
int countByMerchant_IdAndIdempotencyKey(Long merchantId,String idempotencyKey);

@Modifying(clearAutomatically = true, flushAutomatically = true)
@Transactional
@Query(value="UPDATE payments SET status = 'PROCESSING' WHERE id = :paymentId AND status = 'CREATED'",nativeQuery = true)
int atomicExclusionClaim(@Param("paymentId") Long paymentId);

}
