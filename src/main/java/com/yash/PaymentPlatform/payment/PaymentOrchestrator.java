package com.yash.paymentplatform.payment;

import org.springframework.stereotype.Service;

import com.yash.paymentplatform.attempt.PaymentAttempt;
import com.yash.paymentplatform.attempt.PaymentAttemptService;
import com.yash.paymentplatform.attempt.PaymentAttemptStatus;
import com.yash.paymentplatform.common.exceptions.PaymentExecutionAlreadyClaimedException;
import com.yash.paymentplatform.provider.Provider;
import com.yash.paymentplatform.provider.ProviderExecutionOutcome;
import com.yash.paymentplatform.provider.ProviderExecutor;
import com.yash.paymentplatform.provider.ProviderRouter;





@Service
public class PaymentOrchestrator {

    private final ProviderRouter providerRouter;
    private final PaymentAttemptService paymentAttemptService;
    private final PaymentRepository paymentRepository;
    private final ProviderExecutor providerExecutor;
    private final RetryPolicy retryPolicy;
    private final PaymentExclusionClaimService paymentExclusionClaimService;

    public PaymentOrchestrator(
            ProviderRouter providerRouter,
            PaymentAttemptService paymentAttemptService,
            PaymentRepository paymentRepository,
            ProviderExecutor providerExecutor,
            RetryPolicy retryPolicy,
            PaymentExclusionClaimService paymentExclusionClaimService) {
        this.providerRouter = providerRouter;
        this.paymentAttemptService = paymentAttemptService;
        this.paymentRepository=paymentRepository;
        this.providerExecutor=providerExecutor;
        this.retryPolicy = retryPolicy;
        this.paymentExclusionClaimService=paymentExclusionClaimService;
    }

    public PaymentAttempt processPayment(Long paymentId) {
        int attempts=0;
        Payment payment=paymentRepository.findById(paymentId)
            .orElseThrow(() ->
                    new RuntimeException("Payment not found with id: " + paymentId));
        PaymentAttempt latestAttempt= null;

        boolean res=paymentExclusionClaimService.claimPaymentForProcessing(payment.getId());

        if(!res){
            throw new PaymentExecutionAlreadyClaimedException();
        }

        // The conditional bulk update bypasses the entity we loaded above. Reload its
        // committed PROCESSING state before passing it to the provider or saving it.
        payment = paymentRepository.findById(paymentId)
            .orElseThrow(() -> new RuntimeException("Payment not found with id: " + paymentId));

        while (true){
        attempts+=1;
        Provider provider = providerRouter.selectProvider(attempts);
        PaymentAttempt attempt = paymentAttemptService.createPaymentAttempt(paymentId, provider);
        paymentAttemptService.updateStatus(attempt,PaymentAttemptStatus.PROCESSING);
        ProviderExecutionOutcome outcome=providerExecutor.execute(payment,provider);
        latestAttempt=attempt;
        paymentAttemptService.updateOutcome(attempt,outcome);

        if (outcome==ProviderExecutionOutcome.SUCCESS){
            paymentAttemptService.updateStatus(attempt,PaymentAttemptStatus.SUCCEEDED);
            payment.setStatus(PaymentStatus.SUCCEEDED);
            break;
        }
        if(outcome==ProviderExecutionOutcome.TIMEOUT){
            paymentAttemptService.updateStatus(attempt,PaymentAttemptStatus.UNKNOWN);
            payment.setStatus(PaymentStatus.UNKNOWN);
            break;
        }
        else{
            boolean result = retryPolicy.shouldRetry(outcome,attempts);
            if(! result){
                paymentAttemptService.updateStatus(attempt,PaymentAttemptStatus.FAILED);
                payment.setStatus(PaymentStatus.FAILED);
            break;}
            else{
                paymentAttemptService.updateStatus(attempt,PaymentAttemptStatus.FAILED);
            }
        }}

        paymentRepository.save(payment);
        return latestAttempt;

        }

    }

