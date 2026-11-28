package com.yash.paymentplatform.provider;
import java.util.*;

import org.springframework.stereotype.Component;

import com.yash.paymentplatform.attempt.PaymentAttemptRepository;
import com.yash.paymentplatform.attempt.PaymentAttempt;

@Component
public class ProviderRouter {

    private final ProviderRepository providerRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;

    public ProviderRouter(ProviderRepository providerRepository,
    PaymentAttemptRepository paymentAttemptRepository) {
        this.providerRepository = providerRepository;
        this.paymentAttemptRepository=paymentAttemptRepository;
    }

    public Provider selectProvider(int attemptNumber) {
        List<Provider> provider = providerRepository.findByStatusOrderByIdAsc(ProviderStatus.ACTIVE);
        if (provider.isEmpty() ){
            throw new RuntimeException("No Active Providers Found ");
        }
        int size=provider.size();
        int index=(attemptNumber-1)%size;

        return provider.get(index);
    }

    private ProviderHealth calculateProviderHealth(Long providerId){
        List <ProviderExecutionOutcome> eligible_outcomes=List.of(ProviderExecutionOutcome.SUCCESS,ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR,ProviderExecutionOutcome.TIMEOUT);
        List<PaymentAttempt> attempts=paymentAttemptRepository.findTop20ByProvider_IdAndOutcomeInOrderByCreatedAtDesc(providerId,eligible_outcomes);
        double success=0;
        if (attempts.isEmpty()){
            return new ProviderHealth(0.0,0);}
        
        for (PaymentAttempt attempt:attempts){
            if (attempt.getOutcome()==ProviderExecutionOutcome.SUCCESS){
                success+=1;
            }
        }
        return new ProviderHealth(success/attempts.size(),attempts.size());
        
        
    }
}