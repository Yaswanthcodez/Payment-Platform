package com.yash.paymentplatform.payment;
import org.springframework.stereotype.Service;
import com.yash.paymentplatform.payment.dto.PaymentRequest;
import com.yash.paymentplatform.payment.CreatePaymentResult;

@Service
public class PaymentWorkflowService{
    private final PaymentService paymentService;
    private final PaymentOrchestrator paymentOrchestrator;
    private final PaymentRepository paymentRepository;

    public PaymentWorkflowService(PaymentService paymentService,
                                PaymentOrchestrator paymentOrchestrator,
                                PaymentRepository paymentRepository){
                                    this.paymentService=paymentService;
                                    this.paymentOrchestrator=paymentOrchestrator;
                                    this.paymentRepository=paymentRepository;

    }


    public Payment completeWorkflow(PaymentRequest paymentRequest,String idempotencyKey){
        CreatePaymentResult result=paymentService.createPayment(paymentRequest,idempotencyKey);
        if (result.created()){
            paymentOrchestrator.processPayment(result.payment().getId());
        }

        Payment payment=paymentRepository.findById(result.payment().getId())
        .orElseThrow(() ->
                    new RuntimeException("Payment not found with id: " + result.payment().getId()));
        return payment;

    }
}
