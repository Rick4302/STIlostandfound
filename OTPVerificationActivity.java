package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class OTPVerificationActivity extends AppCompatActivity {

    private EditText etOtp1, etOtp2, etOtp3, etOtp4;
    private Button btnVerifyOtp;
    private TextView tvOtpError, tvResendOtp, tvTimer, tvOtpSubtitle;

    private String uid, email, role;
    private CountDownTimer countDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        uid   = getIntent().getStringExtra("uid");
        email = getIntent().getStringExtra("email");
        role  = getIntent().getStringExtra("role");

        bindViews();
        setupOtpInputs();
        setupClickListeners();
        startTimer();

        tvOtpSubtitle.setText("A 4-digit code has been sent to:\n" + email);
    }

    private void bindViews() {
        etOtp1       = findViewById(R.id.etOtp1);
        etOtp2       = findViewById(R.id.etOtp2);
        etOtp3       = findViewById(R.id.etOtp3);
        etOtp4       = findViewById(R.id.etOtp4);
        btnVerifyOtp = findViewById(R.id.btnVerifyOtp);
        tvOtpError   = findViewById(R.id.tvOtpError);
        tvResendOtp  = findViewById(R.id.tvResendOtp);
        tvTimer      = findViewById(R.id.tvTimer);
        tvOtpSubtitle = findViewById(R.id.tvOtpSubtitle);
    }

    // Auto-advance to next field when a digit is entered
    private void setupOtpInputs() {
        etOtp1.addTextChangedListener(new OtpTextWatcher(etOtp1, etOtp2, null));
        etOtp2.addTextChangedListener(new OtpTextWatcher(etOtp2, etOtp3, etOtp1));
        etOtp3.addTextChangedListener(new OtpTextWatcher(etOtp3, etOtp4, etOtp2));
        etOtp4.addTextChangedListener(new OtpTextWatcher(etOtp4, null, etOtp3));
    }

    private void setupClickListeners() {
        btnVerifyOtp.setOnClickListener(v -> verifyOtp());

        tvResendOtp.setOnClickListener(v -> {
            tvResendOtp.setEnabled(false);
            resendOtp();
        });
    }

    private void verifyOtp() {
        String otp = etOtp1.getText().toString()
                + etOtp2.getText().toString()
                + etOtp3.getText().toString()
                + etOtp4.getText().toString();

        if (otp.length() < 4) {
            tvOtpError.setText("Please enter the complete 4-digit OTP.");
            tvOtpError.setVisibility(View.VISIBLE);
            return;
        }

        btnVerifyOtp.setEnabled(false);
        btnVerifyOtp.setText("Verifying...");
        tvOtpError.setVisibility(View.GONE);

        OTPManager.verifyOTP(uid, otp, new OTPManager.OTPCallback() {
            @Override
            public void onSuccess() {
                if (countDownTimer != null) countDownTimer.cancel();
                Toast.makeText(OTPVerificationActivity.this,
                        "Verified successfully!", Toast.LENGTH_SHORT).show();

                // Redirect based on role
                Intent intent;
                if ("admin".equals(role)) {
                    intent = new Intent(OTPVerificationActivity.this,
                            AdminDashboardActivity.class);
                } else {
                    intent = new Intent(OTPVerificationActivity.this,
                            DashboardActivity.class);
                }
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onFailure(String error) {
                btnVerifyOtp.setEnabled(true);
                btnVerifyOtp.setText("VERIFY");
                tvOtpError.setText(error);
                tvOtpError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void resendOtp() {
        String newOtp = OTPManager.generateOTP();

        OTPManager.saveOTPToFirestore(uid, newOtp, new OTPManager.OTPCallback() {
            @Override
            public void onSuccess() {
                OTPManager.sendOTPEmail(email, newOtp, new OTPManager.OTPCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(OTPVerificationActivity.this,
                                "New OTP sent to " + email, Toast.LENGTH_SHORT).show();
                        tvResendOtp.setEnabled(true);
                        startTimer();
                    }

                    @Override
                    public void onFailure(String error) {
                        Toast.makeText(OTPVerificationActivity.this,
                                "Failed to send OTP: " + error, Toast.LENGTH_SHORT).show();
                        tvResendOtp.setEnabled(true);
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(OTPVerificationActivity.this,
                        "Error: " + error, Toast.LENGTH_SHORT).show();
                tvResendOtp.setEnabled(true);
            }
        });
    }

    private void startTimer() {
        if (countDownTimer != null) countDownTimer.cancel();

        countDownTimer = new CountDownTimer(300000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long minutes = millisUntilFinished / 60000;
                long seconds = (millisUntilFinished % 60000) / 1000;
                tvTimer.setText(String.format("Code expires in %d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                tvTimer.setText("OTP expired. Please request a new one.");
                tvTimer.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
    }

    // TextWatcher that auto-advances between OTP fields
    static class OtpTextWatcher implements TextWatcher {
        private final EditText current, next, previous;

        OtpTextWatcher(EditText current, EditText next, EditText previous) {
            this.current  = current;
            this.next     = next;
            this.previous = previous;
        }

        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void afterTextChanged(Editable s) {}

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            if (s.length() == 1 && next != null) {
                next.requestFocus();
            } else if (s.length() == 0 && previous != null) {
                previous.requestFocus();
            }
        }
    }
}