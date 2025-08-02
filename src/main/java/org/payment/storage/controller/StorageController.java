package org.payment.storage.controller;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.payment.storage.model.PaymentRequest;
import org.payment.storage.model.PaymentsSummary;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.NavigableSet;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.stream.Collectors;

@Path("/")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class StorageController {
    private static final NavigableSet<PaymentRequest> buffer = new ConcurrentSkipListSet<>(
            Comparator.comparing(PaymentRequest::getRequestedAt)
                    .thenComparing(p -> p.correlationId)
    );

    @POST
    @Path("/save")
    public void save(PaymentRequest paymentToSave) {
        buffer.add(paymentToSave);
    }

    @GET
    @Path("/payments-summary")
    public PaymentsSummary getSummary(@QueryParam("from") String from, @QueryParam("to") String to) {
        Instant fromInstant = parseDate(from);
        Instant toInstant = parseDate(to);
        return this.getSummary(fromInstant, toInstant);
    }

    private Instant parseDate(String dateStr) {
        if (dateStr == null) return null;
        try {
            return Instant.parse(dateStr);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid date format, must be ISO-8601 in UTC");
        }
    }

    private PaymentsSummary getSummary(Instant from, Instant to) {
        List<PaymentRequest> defaultList = buffer.stream()
                .filter(p -> "default".equalsIgnoreCase(p.provider))
                .filter(p -> isInRange(p.requestedAt, from, to))
                .collect(Collectors.toList());

        List<PaymentRequest> fallbackList = buffer.stream()
                .filter(p -> "fallback".equalsIgnoreCase(p.provider))
                .filter(p -> isInRange(p.requestedAt, from, to))
                .collect(Collectors.toList());

        PaymentsSummary summary = new PaymentsSummary();
        summary.defaultProcessor = buildSummaryData(defaultList);
        summary.fallbackProcessor = buildSummaryData(fallbackList);

        return summary;
    }

    private boolean isInRange(Instant time, Instant from, Instant to) {
        boolean afterFrom = from == null || !time.isBefore(from);
        boolean beforeTo = to == null || !time.isAfter(to);
        return afterFrom && beforeTo;
    }

    private PaymentsSummary.SummaryData buildSummaryData(List<PaymentRequest> list) {
        int totalRequests = list.size();
        BigDecimal totalAmount = list.stream()
                .map(p -> BigDecimal.valueOf(p.amount))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PaymentsSummary.SummaryData(totalRequests, totalAmount);
    }
}
