
package com.RentFlow.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class RazorpayClientService {

    private static final String BASE_URL =
            "https://api.razorpay.com/v1";

    private static final String CURRENCY = "INR";

    private final RestTemplate restTemplate;

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    public RazorpayClientService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * The public Razorpay key ID can be returned to the frontend.
     * Never expose the key secret.
     */
    public String getKeyId() {
        return keyId;
    }

    /**
     * Creates a Razorpay order.
     *
     * Razorpay expects amounts in the smallest currency unit.
     * For INR, 1 rupee = 100 paise.
     */
    public Map<String, Object> createOrder(
            BigDecimal price,
            String receipt) {

        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException(
                    "A paid plan must have a price greater than zero");
        }

        if (receipt == null || receipt.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "A receipt value is required");
        }

        final long amountInPaise;

        try {
            amountInPaise = price
                    .multiply(new BigDecimal("100"))
                    .longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Plan price must be a valid INR amount with "
                            + "no fractional paise",
                    ex);
        }

        Map<String, Object> body = new HashMap<>();
        body.put("amount", amountInPaise);
        body.put("currency", CURRENCY);
        body.put("receipt", receipt);

        HttpEntity<Map<String, Object>> entity =
                new HttpEntity<>(body, createHeaders());

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    BASE_URL + "/orders",
                    HttpMethod.POST,
                    entity,
                    Map.class);

            Map<String, Object> result = response.getBody();

            if (result == null || result.get("id") == null) {
                throw new IllegalStateException(
                        "Razorpay did not return an order ID");
            }

            return result;

        } catch (RestClientException ex) {
            throw new IllegalStateException(
                    "Unable to create Razorpay order",
                    ex);
        }
    }

    /**
     * Verifies Razorpay's checkout signature.
     *
     * The signature is:
     * HMAC-SHA256(orderId + "|" + paymentId, keySecret)
     *
     * Razorpay sends the signature as a hexadecimal string.
     */
    public boolean verifySignature(
            String orderId,
            String paymentId,
            String receivedSignature) {

        if (isBlank(orderId)
                || isBlank(paymentId)
                || isBlank(receivedSignature)
                || isBlank(keySecret)) {
            return false;
        }

        byte[] receivedBytes = hexToBytes(receivedSignature);

        // HMAC-SHA256 produces exactly 32 bytes.
        if (receivedBytes.length != 32) {
            return false;
        }

        try {
            String payload = orderId + "|" + paymentId;

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    keySecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256");

            mac.init(secretKey);

            byte[] expectedBytes = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8));

            // Constant-time comparison helps avoid timing leaks.
            return MessageDigest.isEqual(
                    expectedBytes,
                    receivedBytes);

        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * Fetches payment details directly from Razorpay.
     * The caller must still verify order ID, captured status,
     * amount, and currency before activating a subscription.
     */
    public Map<String, Object> fetchPayment(String paymentId) {

        if (isBlank(paymentId)) {
            throw new IllegalArgumentException(
                    "Razorpay payment ID is required");
        }

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                    BASE_URL + "/payments/" + paymentId,
                    HttpMethod.GET,
                    new HttpEntity<>(createHeaders()),
                    Map.class);

            Map<String, Object> payment = response.getBody();

            if (payment == null) {
                throw new IllegalStateException(
                        "Razorpay returned no payment details");
            }

            return payment;

        } catch (RestClientException ex) {
            throw new IllegalStateException(
                    "Unable to verify payment with Razorpay",
                    ex);
        }
    }

    private HttpHeaders createHeaders() {

        if (isBlank(keyId) || isBlank(keySecret)) {
            throw new IllegalStateException(
                    "Razorpay credentials are not configured");
        }

        HttpHeaders headers = new HttpHeaders();

        headers.setBasicAuth(keyId, keySecret);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(
                Collections.singletonList(MediaType.APPLICATION_JSON));

        return headers;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * Converts a valid 64-character SHA-256 HMAC hex string
     * into 32 bytes. Invalid values return an empty array.
     */
    private byte[] hexToBytes(String hex) {

        if (hex == null
                || hex.length() != 64
                || !hex.matches("[0-9a-fA-F]{64}")) {
            return new byte[0];
        }

        byte[] result = new byte[32];

        for (int i = 0; i < hex.length(); i += 2) {
            result[i / 2] = (byte) Integer.parseInt(
                    hex.substring(i, i + 2),
                    16);
        }

        return result;
    }
}
