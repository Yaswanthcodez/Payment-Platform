package com.yash.paymentplatform.payment;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.yash.paymentplatform.attempt.PaymentAttempt;
import com.yash.paymentplatform.attempt.PaymentAttemptRepository;
import com.yash.paymentplatform.attempt.PaymentAttemptStatus;
import com.yash.paymentplatform.common.exceptions.PaymentExecutionAlreadyClaimedException;
import com.yash.paymentplatform.merchant.Merchant;
import com.yash.paymentplatform.merchant.MerchantRepository;
import com.yash.paymentplatform.provider.Provider;
import com.yash.paymentplatform.provider.ProviderExecutionOutcome;
import com.yash.paymentplatform.provider.ProviderRepository;
import com.yash.paymentplatform.provider.ProviderStatus;
import com.yash.paymentplatform.provider.SimulatedProviderExecutor;

@SpringBootTest
class PaymentOrchestratorTest {

    @Autowired
    private PaymentOrchestrator paymentOrchestrator;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentAttemptRepository paymentAttemptRepository;

    @Autowired
    private ProviderRepository providerRepository;

    @Autowired
    private SimulatedProviderExecutor simulatedProviderExecutor;

    @AfterEach
    void resetoutcome(){
        simulatedProviderExecutor.setOutcome(ProviderExecutionOutcome.SUCCESS);
    }

    @Test
    void shouldCreatePaymentAttemptUsingActiveProvider() {

        Merchant merchant = new Merchant();
        merchant.setName("Test Merchant");
        merchant = merchantRepository.save(merchant);

        Payment payment = new Payment();
        payment.setMerchant(merchant);
        payment.setAmount(10000L);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        payment = paymentRepository.save(payment);

        Provider provider = new Provider();
        provider.setName("Test Provider");
        provider.setStatus(ProviderStatus.ACTIVE);
        provider = providerRepository.save(provider);

        PaymentAttempt attempt =
                paymentOrchestrator.processPayment(payment.getId());
        Payment updatedPayment=paymentRepository.findById(payment.getId())
            .orElseThrow(() ->
                    new RuntimeException("Payment not found with id: "));

        assertEquals(payment.getId(), attempt.getPayment().getId());
        assertEquals(ProviderStatus.ACTIVE, attempt.getProvider().getStatus());
        assertEquals(PaymentAttemptStatus.SUCCEEDED, attempt.getStatus());
        assertEquals(PaymentStatus.SUCCEEDED, updatedPayment.getStatus());
    }

    @Test
    void shouldMarkPaymentAndAttemptAsFailedWhenProviderFails() {
        Merchant merchant = new Merchant();
        merchant.setName("Test Merchant");
        merchant = merchantRepository.save(merchant);

        Payment payment = new Payment();
        payment.setMerchant(merchant);
        payment.setAmount(10000L);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        payment = paymentRepository.save(payment);

        Provider provider = new Provider();
        provider.setName("Test Provider");
        provider.setStatus(ProviderStatus.ACTIVE);
        provider = providerRepository.save(provider);

        simulatedProviderExecutor.setOutcome(ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR);

        PaymentAttempt attempt =
                paymentOrchestrator.processPayment(payment.getId());
        Payment updatedPayment=paymentRepository.findById(payment.getId())
            .orElseThrow(() ->
                    new RuntimeException("Payment not found with id: "));

        assertEquals(payment.getId(), attempt.getPayment().getId());
        assertEquals(ProviderStatus.ACTIVE, attempt.getProvider().getStatus());
        assertEquals(PaymentAttemptStatus.FAILED, attempt.getStatus());
        assertEquals(PaymentStatus.FAILED, updatedPayment.getStatus());
    }

   @Test
    void shouldClaimPaymentForProcessingOnlyOnce() {
        Merchant merchant = new Merchant();
        merchant.setName("Test Merchant");
        merchant = merchantRepository.save(merchant);

        Payment payment = new Payment();
        payment.setMerchant(merchant);
        payment.setAmount(10000L);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        payment = paymentRepository.save(payment);

        PaymentExclusionClaimService claimService = new PaymentExclusionClaimService(paymentRepository);
        assertEquals(true, claimService.claimPaymentForProcessing(payment.getId()));
        assertEquals(false, claimService.claimPaymentForProcessing(payment.getId()));

    }

    @Test
    void shouldNotCreateAnotherAttemptWhenPaymentClaimFails() {
        Merchant merchant = new Merchant();
        merchant.setName("Claimed Merchant");
        merchant = merchantRepository.save(merchant);

        Payment payment = new Payment();
        payment.setMerchant(merchant);
        payment.setAmount(10000L);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        payment = paymentRepository.save(payment);

        Provider provider = new Provider();
        provider.setName("Claimed Provider");
        provider.setStatus(ProviderStatus.ACTIVE);
        providerRepository.save(provider);

        Long paymentId = payment.getId();
        paymentOrchestrator.processPayment(paymentId);
        int attemptsBeforeReplay = paymentAttemptRepository.findByPayment_IdOrderByCreatedAtAsc(paymentId).size();

        assertThrows(PaymentExecutionAlreadyClaimedException.class,
                () -> paymentOrchestrator.processPayment(paymentId));
        assertEquals(attemptsBeforeReplay,
                paymentAttemptRepository.findByPayment_IdOrderByCreatedAtAsc(paymentId).size());
    }

}
