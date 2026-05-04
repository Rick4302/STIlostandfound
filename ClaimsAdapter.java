package com.example.stilostandfound;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ClaimsAdapter extends RecyclerView.Adapter<ClaimsAdapter.ClaimViewHolder> {

    private List<Claim> claims = new ArrayList<>();
    private OnClaimClickListener listener;
    private Context context;
    private boolean isAdminView = false;

    public interface OnClaimClickListener {
        void onClaimClick(Claim claim);
    }

    // Constructor for student view (MyClaimsActivity)
    public ClaimsAdapter(OnClaimClickListener listener) {
        this.listener = listener;
        this.isAdminView = false;
    }

    // Constructor for admin view (PendingClaimsActivity)
    public ClaimsAdapter(Context context, OnClaimClickListener listener, boolean isAdminView) {
        this.context = context;
        this.listener = listener;
        this.isAdminView = isAdminView;
    }

    public void setItems(List<Claim> claims) {
        this.claims = claims;
        notifyDataSetChanged();
    }

    public boolean isEmpty() {
        return claims.isEmpty();
    }

    @NonNull
    @Override
    public ClaimViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (context == null) {
            context = parent.getContext();
        }
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_claim, parent, false);
        return new ClaimViewHolder(view, isAdminView);
    }

    @Override
    public void onBindViewHolder(@NonNull ClaimViewHolder holder, int position) {
        Claim claim = claims.get(position);
        holder.bind(claim, listener, context, isAdminView);
    }

    @Override
    public int getItemCount() {
        return claims.size();
    }

    public static class ClaimViewHolder extends RecyclerView.ViewHolder {
        private TextView tvKeyId, tvItemName, tvClaimedDate, tvStatus, tvRejectionReason;
        private LinearLayout cardClaim, buttonContainer;
        private Button btnPending, btnVerify;
        private boolean isAdminView;

        public ClaimViewHolder(@NonNull View itemView, boolean isAdminView) {
            super(itemView);
            this.isAdminView = isAdminView;

            tvKeyId = itemView.findViewById(R.id.tvKeyId);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvClaimedDate = itemView.findViewById(R.id.tvClaimedDate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvRejectionReason = itemView.findViewById(R.id.tvRejectionReason);
            cardClaim = itemView.findViewById(R.id.cardClaim);

            btnPending = itemView.findViewById(R.id.btnPending);
            btnVerify = itemView.findViewById(R.id.btnVerify);
            buttonContainer = (LinearLayout) btnPending.getParent();
        }

        public void bind(Claim claim, OnClaimClickListener listener, Context context, boolean isAdminView) {
            tvKeyId.setText("Key-ID: " + claim.getKeyId());
            tvItemName.setText(claim.getItemName());
            tvClaimedDate.setText("Claimed on: " + claim.getFormattedDate());

            // Set status with appropriate styling
            String status = claim.getStatus();
            if ("pending".equalsIgnoreCase(status)) {
                tvStatus.setText("Pending Guard Verification");
                tvStatus.setTextColor(itemView.getContext().getColor(android.R.color.holo_orange_dark));
                tvRejectionReason.setVisibility(View.GONE);
            } else if ("approved".equalsIgnoreCase(status)) {
                tvStatus.setText("Claim Approved ✓");
                tvStatus.setTextColor(itemView.getContext().getColor(android.R.color.holo_green_dark));
                tvRejectionReason.setVisibility(View.GONE);
            } else if ("rejected".equalsIgnoreCase(status)) {
                tvStatus.setText("Claim Rejected ✗");
                tvStatus.setTextColor(itemView.getContext().getColor(android.R.color.holo_red_dark));
                if (claim.getRejectionReason() != null && !claim.getRejectionReason().isEmpty()) {
                    tvRejectionReason.setText("Reason: " + claim.getRejectionReason());
                    tvRejectionReason.setVisibility(View.VISIBLE);
                } else {
                    tvRejectionReason.setVisibility(View.GONE);
                }
            }

            // ADMIN VIEW: Show action buttons
            if (isAdminView) {
                buttonContainer.setVisibility(View.VISIBLE);

                if ("pending".equals(claim.getStatus())) {
                    btnPending.setVisibility(View.VISIBLE);
                    btnVerify.setVisibility(View.VISIBLE);
                    btnPending.setText("Pending (2)");
                    btnVerify.setText("Verify & Recover");
                    btnVerify.setEnabled(true);
                } else if ("approved".equals(claim.getStatus())) {
                    btnPending.setVisibility(View.GONE);
                    btnVerify.setVisibility(View.VISIBLE);
                    btnVerify.setText("Approved");
                    btnVerify.setEnabled(false);
                } else if ("rejected".equals(claim.getStatus())) {
                    btnPending.setVisibility(View.GONE);
                    btnVerify.setVisibility(View.VISIBLE);
                    btnVerify.setText("Rejected");
                    btnVerify.setEnabled(false);
                }

                btnPending.setOnClickListener(v -> {
                    // Handle pending status button
                });

                btnVerify.setOnClickListener(v -> {
                    if ("pending".equals(claim.getStatus()) && context != null) {
                        Intent intent = new Intent(context, VerifyNRecoverActivity.class);
                        intent.putExtra("claimId", claim.getClaimId());
                        intent.putExtra("foundItemId", claim.getFoundItemId());
                        intent.putExtra("itemName", claim.getItemName());
                        intent.putExtra("keyId", claim.getKeyId());
                        intent.putExtra("fullName", claim.getFullName());
                        intent.putExtra("claimerEmail", claim.getClaimedBy()); // Pass email/uid
                        context.startActivity(intent);
                    }
                });
            } else {
                // Student view: Hide action buttons
                buttonContainer.setVisibility(View.GONE);
                cardClaim.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onClaimClick(claim);
                    }
                });
            }
        }
    }
}