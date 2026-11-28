package com.yash.paymentplatform.payment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.yash.paymentplatform.provider.ProviderExecutionOutcome;

class RetryPolicyTest {
    private final RetryPolicy retryPolicy = new RetryPolicy();



    @Test
    void retriesTemporaryProviderError() {
        assertTrue(retryPolicy.shouldRetry(
                ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR, 2));
    }

    @Test
    void doesNotRetryAfterMaximumAttempts() {
        assertFalse(retryPolicy.shouldRetry(
                ProviderExecutionOutcome.TEMPORARY_PROVIDER_ERROR, 3));
    }

    @Test
    void doesNotRetryForInsufficientFund() {
        assertFalse(retryPolicy.shouldRetry(
            ProviderExecutionOutcome.INSUFFICIENT_FUNDS, 2));
    }

    @Test
    void shouldNotRetryAfterSuccessfulPayment() {
        assertFalse(retryPolicy.shouldRetry(
                ProviderExecutionOutcome.SUCCESS, 2));
    }

    
} 