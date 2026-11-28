package com.yash.paymentplatform.payment;

import org.springframework.stereotype.Service;

import com.yash.paymentplatform.attempt.PaymentAttempt;
import com.yash.paymentplatform.attempt.PaymentAttemptRepository;
import com.yash.paymentplatform.attempt.PaymentAttemptService;
import com.yash.paymentplatform.attempt.PaymentAttemptStatus;
import com.yash.paymentplatform.common.exceptions.InvalidPaymentResolutionException;
import com.yash.paymentplatform.provider.ProviderExecutionOutcome;

import jakarta.transaction.Transactional;

@Service
class PaymentResolutionService{
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final PaymentAttemptService paymentAttemptService;
    private final PaymentRepository paymentRepository;
    private final RetryPolicy retryPolicy;

    public PaymentResolutionService(
            PaymentAttemptRepository paymentAttemptRepository,
            PaymentAttemptService paymentAttemptService,
            PaymentRepository paymentRepository,
            RetryPolicy retryPolicy) {
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.paymentAttemptService = paymentAttemptService;
        this.paymentRepository = paymentRepository;
        this.retryPolicy = retryPolicy;
    }
    @Transactional
    void resolve(Long attemptId,ProviderExecutionOutcome outcome){
        PaymentAttempt attempt=paymentAttemptRepository.findById(attemptId)
            .orElseThrow(() ->
                    new RuntimeException("Payment not found with id: " + attemptId));
        
        if (attempt.getStatus() != PaymentAttemptStatus.UNKNOWN) {
            throw new InvalidPaymentResolutionException();
        }

        if(outcome==ProviderExecutionOutcome.SUCCESS){
            paymentAttemptService.updateOutcome(attempt, outcome);
            paymentAttemptService.updateStatus(attempt, PaymentAttemptStatus.SUCCEEDED);
            Payment payment=attempt.getPayment();
            payment.setStatus(PaymentStatus.SUCCEEDED);
            paymentRepository.save(payment);
        }

    }

}
