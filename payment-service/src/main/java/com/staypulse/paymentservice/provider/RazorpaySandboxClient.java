package com.staypulse.paymentservice.provider;

import com.staypulse.paymentservice.exception.PaymentProviderException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

/**
 * Integrates with Razorpay Sandbox/Test REST API using Basic Auth and HMAC-SHA256 verification.
 * Never accepts, processes, or stores raw card numbers, CVVs, or PANs.
 * Never returns fake payment success when credentials are absent.
 */
@Component
public class RazorpaySandboxClient {

    private final String keyId;
    private final String keySecret;
    private final RestClient restClient;

    public RazorpaySandboxClient(
            @Value("${app.payment.razorpay.key-id:}") String keyId,
            @Value("${app.payment.razorpay.key-secret:}") String keySecret,
            @Value("${app.payment.razorpay.api-url:https://api.razorpay.com/v1}") String apiUrl) {
        this.keyId = keyId == null ? "" : keyId.trim();
        this.keySecret = keySecret == null ? "" : keySecret.trim();
        this.restClient = RestClient.builder().baseUrl(apiUrl).build();
    }

    public boolean isConfigured() {
        return !keyId.isEmpty() && !keySecret.isEmpty();
    }

    public String getKeyId() {
        ensureConfigured();
        return keyId;
    }

    @SuppressWarnings("unchecked")
    public String createOrder(long amountInSubunits, String currency, String receipt) {
        ensureConfigured();
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/orders")
                    .header("Authorization", basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "amount", amountInSubunits,
                            "currency", currency,
                            "receipt", receipt
                    ))
                    .retrieve()
                    .body(Map.class);
            if (response == null || response.get("id") == null) {
                throw new PaymentProviderException("Payment provider returned an invalid order response");
            }
            return response.get("id").toString();
        } catch (RestClientException ex) {
            throw new PaymentProviderException("Failed to create payment order with Razorpay sandbox");
        }
    }

    @SuppressWarnings("unchecked")
    public String createRefund(String providerPaymentId, long amountInSubunits) {
        ensureConfigured();
        try {
            Map<String, Object> response = restClient.post()
                    .uri("/payments/{paymentId}/refund", providerPaymentId)
                    .header("Authorization", basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("amount", amountInSubunits))
                    .retrieve()
                    .body(Map.class);
            if (response == null || response.get("id") == null) {
                throw new PaymentProviderException("Payment provider returned an invalid refund response");
            }
            return response.get("id").toString();
        } catch (RestClientException ex) {
            throw new PaymentProviderException("Failed to initiate refund with Razorpay sandbox");
        }
    }

    /**
     * Verifies Razorpay checkout signature using constant-time HMAC-SHA256 comparison:
     * HMAC_SHA256(orderId + "|" + paymentId, keySecret)
     */
    public boolean verifySignature(String orderId, String paymentId, String providedSignature) {
        ensureConfigured();
        if (orderId == null || paymentId == null || providedSignature == null) {
            return false;
        }
        String payload = orderId + "|" + paymentId;
        String expected = computeHmacSha256Hex(payload, keySecret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    static String computeHmacSha256Hex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 signature", ex);
        }
    }

    private void ensureConfigured() {
        if (!isConfigured()) {
            throw new PaymentProviderException(
                    "Payment sandbox credentials are not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET."
            );
        }
    }

    private String basicAuthHeader() {
        String creds = keyId + ":" + keySecret;
        return "Basic " + Base64.getEncoder().encodeToString(creds.getBytes(StandardCharsets.UTF_8));
    }
}
