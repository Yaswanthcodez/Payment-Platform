package com.yash.paymentplatform.provider;

public enum ProviderExecutionOutcome {
    SUCCESS,
    INSUFFICIENT_FUNDS,
    INVALID_PAYMENT_DETAILS,
    TEMPORARY_PROVIDER_ERROR,
    TIMEOUT;
}