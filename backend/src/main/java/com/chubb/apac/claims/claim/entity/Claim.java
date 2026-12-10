package com.chubb.apac.claims.claim.entity;

import com.chubb.apac.claims.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "claims", indexes = {
        @Index(name = "idx_claims_number", columnList = "claim_number", unique = true),
        @Index(name = "idx_claims_customer", columnList = "customer_id"),
        @Index(name = "idx_claims_officer", columnList = "assigned_officer_id"),
        @Index(name = "idx_claims_status_market", columnList = "status, market_code"),
        @Index(name = "idx_claims_created_at", columnList = "created_at")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "claim_number", nullable = false, unique = true, length = 32)
    private String claimNumber;

    @Column(name = "policy_number", nullable = false, length = 50)
    private String policyNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_officer_id")
    private User assignedOfficer;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_type", nullable = false, length = 20)
    private ClaimType claimType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClaimStatus status;

    @Column(name = "market_code", nullable = false, length = 5)
    private String marketCode;

    @Column(nullable = false, length = 5)
    private String currency;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(name = "incident_location", nullable = false, length = 255)
    private String incidentLocation;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "vehicle_registration", length = 40)
    private String vehicleRegistration;

    @Column(name = "property_address", length = 255)
    private String propertyAddress;

    @Column(name = "estimated_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedAmount;

    @Column(name = "approved_amount", precision = 19, scale = 4)
    private BigDecimal approvedAmount;

    @Column(name = "settled_amount", precision = 19, scale = 4)
    private BigDecimal settledAmount;

    @Column(name = "info_request_message", length = 1000)
    private String infoRequestMessage;

    @Version
    private Long version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "closed_at")
    private Instant closedAt;
}
