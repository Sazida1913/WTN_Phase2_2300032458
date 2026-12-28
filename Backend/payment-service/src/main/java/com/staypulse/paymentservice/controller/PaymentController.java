package com.staypulse.paymentservice.controller;

import com.staypulse.paymentservice.dto.*;
import com.staypulse.paymentservice.security.JwtPrincipal;
import com.staypulse.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/api/payments/test")
    public Map<String, String> test() {
        return Map.of("service", "payment-service", "status", "UP");
    }

    @PostMapping("/api/payments/initiate")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<PaymentInitiationResponse> initiate(
            @Valid @RequestBody InitiatePaymentRequest request,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.initiatePayment(request, principal, authHeader));
    }

    @PostMapping("/api/payments/verify")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<PaymentResponse> verify(
            @Valid @RequestBody VerifyPaymentRequest request,
            Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.verifyPayment(request, principal));
    }

    @GetMapping("/api/payments/my")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.getMyPayments(principal));
    }

    @GetMapping("/api/payments/booking/{bookingId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<List<PaymentResponse>> getBookingPayments(
            @PathVariable Long bookingId, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.getBookingPayments(bookingId, principal));
    }

    @GetMapping("/api/payments/{id}/invoice")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'MANAGER', 'ADMIN')")
    public ResponseEntity<InvoiceResponse> getInvoice(
            @PathVariable Long id, Authentication authentication) {
        JwtPrincipal principal = (JwtPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.getInvoice(id, principal));
    }

    @PostMapping("/api/payments/{id}/refund")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ResponseEntity<PaymentResponse> refund(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.refundPayment(id));
    }

    @GetMapping("/api/admin/payments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PaymentResponse>> listAllPayments() {
        return ResponseEntity.ok(paymentService.listAllForAdmin());
    }
}
