package com.yash.paymentplatform.common.exceptions;

public class PaymentExecutionAlreadyClaimedException extends  RuntimeException{
    public PaymentExecutionAlreadyClaimedException(){
            super("Payment Execution Claim Not Acquired !");
    }
}