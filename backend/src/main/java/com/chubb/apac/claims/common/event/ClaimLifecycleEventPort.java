package com.chubb.apac.claims.common.event;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.user.entity.User;

import java.math.BigDecimal;

public interface ClaimLifecycleEventPort {
    void publishClaimSubmitted(Claim claim);
    void publishClaimAssigned(Claim claim, User officer);
    void publishAdditionalInfoRequested(Claim claim, User officer, String message);
    void publishClaimApproved(Claim claim, User officer, BigDecimal approvedAmount, String remarks);
    void publishClaimRejected(Claim claim, User officer, String remarks);
    void publishClaimSettled(Claim claim, User settledBy, BigDecimal settledAmount, String paymentReference);
}
