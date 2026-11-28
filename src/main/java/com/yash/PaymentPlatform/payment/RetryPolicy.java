package com.yash.paymentplatform.payment;
import org.springframework.stereotype.Component;

import com.yash.paymentplatform.provider.ProviderExecutionOutcome;
@Component
public class RetryPolicy{
    private static final int MAX_ATTEMPTS=3;
    public boolean shouldRetry(ProviderExecutionOutcome outcome,int attemptsMade){
            if(outcome==ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR){
                if (attemptsMade<MAX_ATTEMPTS){return true;}}
            return false;
            
    }
}