package com.yash.paymentplatform.payment;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.yash.paymentplatform.attempt.PaymentAttempt;
import com.yash.paymentplatform.attempt.PaymentAttemptRepository;
import com.yash.paymentplatform.attempt.PaymentAttemptStatus;
import com.yash.paymentplatform.merchant.Merchant;
import com.yash.paymentplatform.merchant.MerchantRepository;
import com.yash.paymentplatform.provider.Provider;
import com.yash.paymentplatform.provider.ProviderExecutionOutcome;
import com.yash.paymentplatform.provider.ProviderExecutor;
import com.yash.paymentplatform.provider.ProviderRepository;
import com.yash.paymentplatform.provider.ProviderStatus;

@SpringBootTest
class PaymentOrchestratorRetryTest{
    @MockitoBean
    private ProviderExecutor providerExecutor;

    @Autowired
    private PaymentOrchestrator paymentOrchestrator;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ProviderRepository providerRepository;

    @Autowired
    private PaymentAttemptRepository paymentAttemptRepository;

    @Autowired
    private PaymentResolutionService paymentResolutionService;
    
    @Test
    void shouldRetryAfterTemoraryProviderError(){
    when(providerExecutor.execute(any(Payment.class), any(Provider.class)))
    .thenReturn(
        ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,
        ProviderExecutionOutcome.SUCCESS
    );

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
        
    List<PaymentAttempt> attempts =
    paymentAttemptRepository.findByPayment_IdOrderByCreatedAtAsc(payment.getId());
        
    assertEquals(PaymentStatus.SUCCEEDED, updatedPayment.getStatus());
    assertEquals(2, attempts.size());
    assertEquals(PaymentAttemptStatus.FAILED, attempts.get(0).getStatus());
    assertEquals(ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,attempts.get(0).getOutcome());
    assertEquals(PaymentAttemptStatus.SUCCEEDED, attempts.get(1).getStatus());
    assertEquals(ProviderExecutionOutcome.SUCCESS, attempts.get(1).getOutcome());

    }

    @Test
    void shouldStopRetryAfterMaximumAttempts(){
    when(providerExecutor.execute(any(Payment.class), any(Provider.class)))
    .thenReturn(
        ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,
        ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,
        ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR
    );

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
        
    List<PaymentAttempt> attempts =
    paymentAttemptRepository.findByPayment_IdOrderByCreatedAtAsc(payment.getId());
        
    assertEquals(PaymentStatus.FAILED, updatedPayment.getStatus());
    assertEquals(3, attempts.size());
    assertEquals(PaymentAttemptStatus.FAILED, attempts.get(0).getStatus());
    assertEquals(ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,attempts.get(0).getOutcome());
    assertEquals(PaymentAttemptStatus.FAILED, attempts.get(1).getStatus());
    assertEquals(ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,attempts.get(1).getOutcome());
    assertEquals(PaymentAttemptStatus.FAILED, attempts.get(2).getStatus());
    assertEquals(ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,attempts.get(2).getOutcome());
    
    

    }

    @Test
    void shouldMarkPaymentAndAttemptAsUnknownWhenProviderTimesOut(){

        
        when(providerExecutor.execute(any(Payment.class), any(Provider.class)))
    .thenReturn(
        ProviderExecutionOutcome.TIMEOUT);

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
        
        List<PaymentAttempt> attempts =
        paymentAttemptRepository.findByPayment_IdOrderByCreatedAtAsc(updatedPayment.getId());
        assertEquals(PaymentStatus.UNKNOWN, updatedPayment.getStatus());
        assertEquals(1, attempts.size());
        assertEquals(PaymentAttemptStatus.UNKNOWN, attempts.get(0).getStatus());
        assertEquals(ProviderExecutionOutcome.TIMEOUT,attempts.get(0).getOutcome());
    }

    @Test
    void shouldUpdateSuccessAfterUnknown(){
        when(providerExecutor.execute(any(Payment.class), any(Provider.class)))
    .thenReturn(
        ProviderExecutionOutcome.TIMEOUT);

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
       
        paymentResolutionService.resolve(attempt.getId(),ProviderExecutionOutcome.SUCCESS);

        Long paymentId = payment.getId();
        Payment updatedPayment=paymentRepository.findById(paymentId)
            .orElseThrow(() ->
                new RuntimeException("Payment not found with id: " + paymentId));
        
        PaymentAttempt updatedPaymentAttempt=paymentAttemptRepository.findById(attempt.getId())
            .orElseThrow(() ->
                    new RuntimeException("Payment Attempt not found with id: " + attempt.getId()));

        assertEquals(PaymentAttemptStatus.SUCCEEDED, updatedPaymentAttempt.getStatus());
        assertEquals(ProviderExecutionOutcome.SUCCESS, updatedPaymentAttempt.getOutcome());
        assertEquals(PaymentStatus.SUCCEEDED,updatedPayment.getStatus());

    }

}