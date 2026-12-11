
package net.javaguides.ems_backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.javaguides.ems_backend.entity.Admin;
import net.javaguides.ems_backend.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.security.SecureRandom;

@Service
public class ForgotPasswordService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    @Value("${RESEND_API_KEY}")
    private String resendApiKey;

    @Value("${RESEND_FROM_EMAIL:onboarding@resend.dev}")
    private String resendFromEmail;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, OtpData> otpStorage =
            new ConcurrentHashMap<>();

    private static final long OTP_EXPIRY_SECONDS = 300;
    private static final int MAX_ATTEMPTS = 5;

    public ForgotPasswordService(
            AdminRepository adminRepository,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper) {

        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    public void sendOtp(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Please enter your registered email."
            );
        }

        String normalizedEmail = email.trim().toLowerCase();

        Admin admin = adminRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException(
                        "If the account exists, an OTP will be sent."
                ));

        String otp = String.format(
                "%06d", secureRandom.nextInt(1_000_000)
        );

        OtpData data = new OtpData(
                otp,
                Instant.now().plusSeconds(OTP_EXPIRY_SECONDS)
        );

        otpStorage.put(normalizedEmail, data);

        try {
            sendEmail(
                    admin.getEmail(),
                    "EMS Password Reset OTP",
                    "Hello " + admin.getName() + ",\n\n"
                            + "Your password reset OTP is: " + otp + "\n\n"
                            + "This OTP expires in 5 minutes.\n"
                            + "Do not share this code with anyone."
            );

        } catch (RuntimeException ex) {

            otpStorage.remove(normalizedEmail, data);

            System.err.println(
                    "Failed to send password reset OTP: "
                            + ex.getMessage()
            );

            throw new IllegalStateException(
                    "Unable to send OTP. Please check the email configuration."
            );
        }
    }

    private void sendEmail(
            String recipient,
            String subject,
            String text) {

        Map<String, Object> payload = Map.of(
                "from", resendFromEmail,
                "to", List.of(recipient),
                "subject", subject,
                "text", text
        );

        try {
            String requestBody =
                    objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.resend.com/emails"))
                    .header(
                            "Authorization",
                            "Bearer " + resendApiKey
                    )
                    .header(
                            "Content-Type",
                            "application/json"
                    )
                    .POST(
                            HttpRequest.BodyPublishers.ofString(requestBody)
                    )
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Resend API returned HTTP "
                                + response.statusCode()
                                + ": " + response.body()
                );
            }

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Email sending was interrupted.", ex
            );

        } catch (IOException ex) {

            throw new IllegalStateException(
                    "Could not connect to Resend.", ex
            );
        }
    }

    @Transactional
    public void resetPassword(
            String email,
            String otp,
            String newPassword) {

        if (email == null || email.isBlank()
                || otp == null || otp.isBlank()) {
            throw new IllegalArgumentException(
                    "Email and OTP are required."
            );
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        String normalizedEmail = email.trim().toLowerCase();
        OtpData data = otpStorage.get(normalizedEmail);

        if (data == null) {
            throw new IllegalArgumentException(
                    "Request a new OTP first."
            );
        }

        synchronized (data) {

            if (otpStorage.get(normalizedEmail) != data) {
                throw new IllegalArgumentException(
                        "OTP is invalid or expired. Request a new one."
                );
            }

            if (Instant.now().isAfter(data.expiresAt)) {
                otpStorage.remove(normalizedEmail, data);
                throw new IllegalArgumentException(
                        "OTP expired. Request a new one."
                );
            }

            if (data.attempts >= MAX_ATTEMPTS) {
                otpStorage.remove(normalizedEmail, data);
                throw new IllegalArgumentException(
                        "Too many attempts. Request a new OTP."
                );
            }

            data.attempts++;

            if (!data.otp.equals(otp.trim())) {
                throw new IllegalArgumentException("Invalid OTP.");
            }

            Admin admin = adminRepository.findByEmail(normalizedEmail)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Unable to reset password."
                    ));

            admin.setPassword(passwordEncoder.encode(newPassword));
            adminRepository.save(admin);

            otpStorage.remove(normalizedEmail, data);
        }
    }

    private static class OtpData {

        private final String otp;
        private final Instant expiresAt;
        private int attempts;

        private OtpData(String otp, Instant expiresAt) {
            this.otp = otp;
            this.expiresAt = expiresAt;
            this.attempts = 0;
        }
    }
}


