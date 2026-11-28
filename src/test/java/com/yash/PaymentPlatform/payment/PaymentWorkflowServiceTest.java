package com.yash.paymentplatform.payment;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.yash.paymentplatform.payment.dto.PaymentRequest;

class PaymentWorkflowServiceTest {

    @Test
    void replayReturnsExistingPaymentWithoutCallingOrchestrator() {
        PaymentService paymentService = Mockito.mock(PaymentService.class);
        PaymentOrchestrator orchestrator = Mockito.mock(PaymentOrchestrator.class);
        PaymentRepository paymentRepository = Mockito.mock(PaymentRepository.class);
        PaymentRequest request = new PaymentRequest();
        Payment payment = Mockito.mock(Payment.class);
        when(payment.getId()).thenReturn(42L);
        when(paymentService.createPayment(request, "key"))
                .thenReturn(new CreatePaymentResult(payment, false));
        when(paymentRepository.findById(42L)).thenReturn(Optional.of(payment));

        Payment result = new PaymentWorkflowService(paymentService, orchestrator, paymentRepository)
                .completeWorkflow(request, "key");

        assertSame(payment, result);
        verify(orchestrator, never()).processPayment(42L);
    }

    @Test
    void newlyCreatedPaymentIsOrchestrated() {
        PaymentService paymentService = Mockito.mock(PaymentService.class);
        PaymentOrchestrator orchestrator = Mockito.mock(PaymentOrchestrator.class);
        PaymentRepository paymentRepository = Mockito.mock(PaymentRepository.class);
        PaymentRequest request = new PaymentRequest();
        Payment payment = Mockito.mock(Payment.class);
        when(payment.getId()).thenReturn(43L);
        when(paymentService.createPayment(request, "new-key"))
                .thenReturn(new CreatePaymentResult(payment, true));
        when(paymentRepository.findById(43L)).thenReturn(Optional.of(payment));

        Payment result = new PaymentWorkflowService(paymentService, orchestrator, paymentRepository)
                .completeWorkflow(request, "new-key");

        assertSame(payment, result);
        verify(orchestrator).processPayment(43L);
    }
}
