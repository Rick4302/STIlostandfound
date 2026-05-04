package com.example.stilostandfound;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Random;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class OTPManager {

    private static final String TAG = "OTPManager";
    // Replace with your Gmail and app password
    private static final String SENDER_EMAIL = "stilostandfound23@gmail.com";
    private static final String SENDER_PASSWORD = "qhai szuz vshu wdyw"; // Gmail App Password

    public interface OTPCallback {
        void onSuccess();
        void onFailure(String error);
    }

    // Generate a 4-digit OTP
    public static String generateOTP() {
        return String.format("%04d", new Random().nextInt(10000));
    }

    // Save OTP to Firestore with expiry (5 minutes)
    public static void saveOTPToFirestore(String uid, String otp, OTPCallback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> otpData = new HashMap<>();
        otpData.put("otp", otp);
        otpData.put("createdAt", Timestamp.now());
        otpData.put("expiresAt", new Timestamp(
                System.currentTimeMillis() / 1000 + 300, 0)); // 5 min expiry
        otpData.put("used", false);

        db.collection("otps").document(uid).set(otpData)
                .addOnSuccessListener(v -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // Send OTP via Gmail SMTP
    public static void sendOTPEmail(String recipientEmail, String otp, OTPCallback callback) {
        new Thread(() -> {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD);
                    }
                });

                MimeMessage message = new MimeMessage(session);
                message.setFrom(new InternetAddress(SENDER_EMAIL));
                message.addRecipient(Message.RecipientType.TO,
                        new InternetAddress(recipientEmail));
                message.setSubject("STI Lost & Found - Your OTP Code");
                message.setText(
                        "Your One-Time Password (OTP) for STI Lost & Found is:\n\n" +
                                "[ " + otp + " ]\n\n" +
                                "This code expires in 5 minutes.\n" +
                                "Do not share this code with anyone."
                );

                Transport.send(message);

                new Handler(Looper.getMainLooper()).post(callback::onSuccess);

            } catch (Exception e) {
                Log.e(TAG, "Email send failed: " + e.getMessage());
                new Handler(Looper.getMainLooper()).post(() ->
                        callback.onFailure(e.getMessage()));
            }
        }).start();
    }

    // Verify OTP from Firestore
    public static void verifyOTP(String uid, String enteredOtp, OTPCallback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("otps").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        callback.onFailure("OTP not found. Please request a new one.");
                        return;
                    }

                    String savedOtp = doc.getString("otp");
                    Boolean used = doc.getBoolean("used");
                    Timestamp expiresAt = doc.getTimestamp("expiresAt");

                    // Check if already used
                    if (Boolean.TRUE.equals(used)) {
                        callback.onFailure("OTP already used. Please request a new one.");
                        return;
                    }

                    // Check expiry
                    if (expiresAt != null &&
                            expiresAt.toDate().before(new java.util.Date())) {
                        callback.onFailure("OTP has expired. Please request a new one.");
                        return;
                    }

                    // Check match
                    if (enteredOtp.equals(savedOtp)) {
                        // Mark as used
                        db.collection("otps").document(uid)
                                .update("used", true);
                        callback.onSuccess();
                    } else {
                        callback.onFailure("Incorrect OTP. Please try again.");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }
}