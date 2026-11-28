package com.yash.paymentplatform.common.exceptions;

public class InvalidPaymentResolutionException extends  RuntimeException{
    public InvalidPaymentResolutionException(){
            super("Payment attempt can only be resolved when its status is UNKNOWN.");
    }
}