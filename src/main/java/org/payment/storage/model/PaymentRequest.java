package org.payment.storage.model;

import java.time.Instant;
import java.util.Objects;

public class PaymentRequest {
    public String correlationId;
    public Double amount;
    public Instant requestedAt;
    public String provider;

    public PaymentRequest() {
    }

    public PaymentRequest(String correlationId, Double amount, Instant requestedAt, String provider) {
        this.correlationId = correlationId;
        this.amount = amount;
        this.requestedAt = requestedAt;
        this.provider = provider;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        PaymentRequest that = (PaymentRequest) o;
        return Objects.equals(correlationId, that.correlationId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(correlationId);
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }
}
