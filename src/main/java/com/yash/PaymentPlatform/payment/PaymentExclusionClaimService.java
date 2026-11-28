package com.yash.paymentplatform.payment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class PaymentExclusionClaimService{
    private final PaymentRepository paymentRepository;

    public PaymentExclusionClaimService(PaymentRepository paymentRepository){
        this.paymentRepository=paymentRepository;
    }


    @Transactional
    public boolean claimPaymentForProcessing(Long paymentId){
        int res=paymentRepository.atomicExclusionClaim(paymentId);
        return res==1;
    }
}