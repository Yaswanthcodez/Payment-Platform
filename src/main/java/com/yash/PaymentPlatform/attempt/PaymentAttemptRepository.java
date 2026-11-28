package com.yash.paymentplatform.attempt;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.yash.paymentplatform.provider.ProviderExecutionOutcome;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {
List<PaymentAttempt> findByPayment_IdOrderByCreatedAtAsc(Long paymentId);

List<PaymentAttempt> findTop20ByProvider_IdAndOutcomeInOrderByCreatedAtDesc(
    Long providerId,
    List<ProviderExecutionOutcome> outcomes
);
}