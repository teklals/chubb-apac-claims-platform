package com.chubb.apac.claims.settlement.entity;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "claim_settlements", indexes = {
        @Index(name = "idx_settlement_claim", columnList = "claim_id", unique = true),
        @Index(name = "idx_settlement_reference", columnList = "payment_reference", unique = true)
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClaimSettlement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false, unique = true)
    private Claim claim;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "settled_by_id", nullable = false)
    private User settledBy;

    @Column(name = "settlement_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal settlementAmount;

    @Column(nullable = false, length = 5)
    private String currency;

    @Column(name = "payment_reference", nullable = false, unique = true, length = 80)
    private String paymentReference;

    @Column(name = "payment_method", nullable = false, length = 50)
    private String paymentMethod;

    @Column(length = 1000)
    private String notes;

    @CreatedDate
    @Column(name = "settled_at", nullable = false, updatable = false)
    private Instant settledAt;
}
