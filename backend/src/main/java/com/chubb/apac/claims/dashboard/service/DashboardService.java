package com.chubb.apac.claims.dashboard.service;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.common.ApacMarket;
import com.chubb.apac.claims.dashboard.dto.DashboardSummaryDto;
import com.chubb.apac.claims.dashboard.dto.LiabilityExposureDto;
import com.chubb.apac.claims.dashboard.dto.MarketLiabilityDto;
import com.chubb.apac.claims.dashboard.dto.OfficerWorkloadDto;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final List<ClaimStatus> PENDING_CUSTOMER_STATUSES = List.of(
            ClaimStatus.SUBMITTED,
            ClaimStatus.ASSIGNED,
            ClaimStatus.UNDER_REVIEW,
            ClaimStatus.MORE_INFO_REQUIRED
    );

    private static final List<ClaimStatus> CLOSED_STATUSES = List.of(
            ClaimStatus.REJECTED,
            ClaimStatus.SETTLED
    );

    private static final List<ClaimStatus> COMPLETED_STATUSES = List.of(
            ClaimStatus.APPROVED,
            ClaimStatus.REJECTED,
            ClaimStatus.SETTLED
    );

    private final ClaimRepository claimRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public DashboardSummaryDto getSummary(UserPrincipal principal) {
        return switch (principal.getRole()) {
            case CUSTOMER -> buildCustomerSummary(principal.getId());
            case CLAIMS_OFFICER -> buildOfficerSummary(principal.getId());
            case MANAGER -> buildManagerSummary();
        };
    }

    @Transactional(readOnly = true)
    public List<OfficerWorkloadDto> getWorkload() {
        List<User> activeOfficers = userRepository.findByRoleAndActiveTrue(Role.CLAIMS_OFFICER);
        Map<UUID, OfficerWorkloadDto> workloadByOfficer = new LinkedHashMap<>();

        for (User officer : activeOfficers) {
            workloadByOfficer.put(officer.getId(), OfficerWorkloadDto.builder()
                    .officerId(officer.getId())
                    .officerName(officer.getFullName())
                    .officerEmail(officer.getEmail())
                    .marketCode(officer.getMarketCode())
                    .assignedCount(0)
                    .underReviewCount(0)
                    .moreInfoCount(0)
                    .completedCount(0)
                    .activeWorkloadCount(0)
                    .build());
        }

        for (Object[] row : claimRepository.aggregateOfficerWorkload()) {
            UUID officerId = (UUID) row[0];
            long assigned = ((Number) row[4]).longValue();
            long underReview = ((Number) row[5]).longValue();
            long moreInfo = ((Number) row[6]).longValue();
            long completed = ((Number) row[7]).longValue();

            OfficerWorkloadDto dto = workloadByOfficer.get(officerId);
            if (dto != null) {
                dto.setAssignedCount(assigned);
                dto.setUnderReviewCount(underReview);
                dto.setMoreInfoCount(moreInfo);
                dto.setCompletedCount(completed);
                dto.setActiveWorkloadCount(assigned + underReview + moreInfo);
            }
        }

        return new ArrayList<>(workloadByOfficer.values());
    }

    @Transactional(readOnly = true)
    public LiabilityExposureDto getLiability() {
        Map<ClaimStatus, Long> statusCounts = buildStatusCountsMap();
        long outstandingCount = statusCounts.entrySet().stream()
                .filter(e -> !CLOSED_STATUSES.contains(e.getKey()))
                .mapToLong(Map.Entry::getValue)
                .sum();

        BigDecimal totalNominal = claimRepository.sumTotalOutstandingLiability(CLOSED_STATUSES);
        List<MarketLiabilityDto> byMarket = buildMarketLiabilityList();

        List<LiabilityExposureDto.TypeLiabilityDto> byType = new ArrayList<>();
        for (Object[] row : claimRepository.findOutstandingLiabilityByType(CLOSED_STATUSES)) {
            byType.add(LiabilityExposureDto.TypeLiabilityDto.builder()
                    .claimType((ClaimType) row[0])
                    .outstandingClaims(((Number) row[1]).longValue())
                    .outstandingExposure((BigDecimal) row[2])
                    .build());
        }

        return LiabilityExposureDto.builder()
                .totalOutstandingClaims(outstandingCount)
                .totalNominalExposure(totalNominal != null ? totalNominal : BigDecimal.ZERO)
                .byMarket(byMarket)
                .byClaimType(byType)
                .countsByStatus(statusCounts)
                .build();
    }

    private DashboardSummaryDto buildCustomerSummary(UUID customerId) {
        long total = claimRepository.countByCustomerId(customerId);
        long pending = claimRepository.countByCustomerIdAndStatusIn(customerId, PENDING_CUSTOMER_STATUSES);
        long approved = claimRepository.countByCustomerIdAndStatusIn(customerId, List.of(ClaimStatus.APPROVED));
        long settled = claimRepository.countByCustomerIdAndStatusIn(customerId, List.of(ClaimStatus.SETTLED));
        long rejected = claimRepository.countByCustomerIdAndStatusIn(customerId, List.of(ClaimStatus.REJECTED));

        return DashboardSummaryDto.builder()
                .role(Role.CUSTOMER.name())
                .totalClaims(total)
                .pendingClaims(pending)
                .approvedClaims(approved + settled)
                .settledClaims(settled)
                .rejectedClaims(rejected)
                .build();
    }

    private DashboardSummaryDto buildOfficerSummary(UUID officerId) {
        long unassigned = claimRepository.countByStatus(ClaimStatus.SUBMITTED);
        long assigned = claimRepository.countByAssignedOfficerIdAndStatusIn(
                officerId, List.of(ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW, ClaimStatus.MORE_INFO_REQUIRED));
        long pendingReviews = claimRepository.countByAssignedOfficerIdAndStatusIn(
                officerId, List.of(ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW));
        long infoRequests = claimRepository.countByAssignedOfficerIdAndStatusIn(
                officerId, List.of(ClaimStatus.MORE_INFO_REQUIRED));
        long completed = claimRepository.countByAssignedOfficerIdAndStatusIn(
                officerId, COMPLETED_STATUSES);

        return DashboardSummaryDto.builder()
                .role(Role.CLAIMS_OFFICER.name())
                .unassignedClaims(unassigned)
                .assignedClaims(assigned)
                .pendingReviews(pendingReviews)
                .additionalInfoRequests(infoRequests)
                .completedClaims(completed)
                .build();
    }

    private DashboardSummaryDto buildManagerSummary() {
        Map<ClaimStatus, Long> statusCounts = buildStatusCountsMap();
        long total = statusCounts.values().stream().mapToLong(Long::longValue).sum();
        long outstanding = statusCounts.entrySet().stream()
                .filter(e -> !CLOSED_STATUSES.contains(e.getKey()))
                .mapToLong(Map.Entry::getValue)
                .sum();

        List<Claim> closedClaims = claimRepository.findAllClosedClaims();
        double avgHours = 0.0;
        if (!closedClaims.isEmpty()) {
            double totalHours = closedClaims.stream()
                    .filter(c -> c.getCreatedAt() != null && c.getClosedAt() != null)
                    .mapToDouble(c -> Duration.between(c.getCreatedAt(), c.getClosedAt()).toMinutes() / 60.0)
                    .sum();
            avgHours = Math.round((totalHours / closedClaims.size()) * 100.0) / 100.0;
        }

        BigDecimal totalLiability = claimRepository.sumTotalOutstandingLiability(CLOSED_STATUSES);

        return DashboardSummaryDto.builder()
                .role(Role.MANAGER.name())
                .totalClaims(total)
                .totalOutstandingClaims(outstanding)
                .averageProcessingTimeHours(avgHours)
                .totalOutstandingLiability(totalLiability != null ? totalLiability : BigDecimal.ZERO)
                .claimsByStatus(statusCounts)
                .claimsByMarket(buildMarketLiabilityList())
                .build();
    }

    private Map<ClaimStatus, Long> buildStatusCountsMap() {
        Map<ClaimStatus, Long> map = new EnumMap<>(ClaimStatus.class);
        for (ClaimStatus s : ClaimStatus.values()) {
            map.put(s, 0L);
        }
        for (Object[] row : claimRepository.countClaimsGroupedByStatus()) {
            map.put((ClaimStatus) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    private List<MarketLiabilityDto> buildMarketLiabilityList() {
        Map<String, MarketLiabilityDto> byMarket = new LinkedHashMap<>();
        for (ApacMarket market : ApacMarket.values()) {
            byMarket.put(market.getMarketCode(), MarketLiabilityDto.builder()
                    .marketCode(market.getMarketCode())
                    .countryName(market.getCountryName())
                    .currency(market.getCurrency())
                    .totalClaims(0)
                    .outstandingClaims(0)
                    .outstandingExposure(BigDecimal.ZERO)
                    .build());
        }

        // Total claims per market
        for (Claim claim : claimRepository.findAll()) {
            MarketLiabilityDto dto = byMarket.get(claim.getMarketCode());
            if (dto != null) {
                dto.setTotalClaims(dto.getTotalClaims() + 1);
            }
        }

        for (Object[] row : claimRepository.findOutstandingLiabilityByMarket(CLOSED_STATUSES)) {
            String marketCode = (String) row[0];
            long count = ((Number) row[2]).longValue();
            BigDecimal exposure = (BigDecimal) row[3];
            MarketLiabilityDto dto = byMarket.get(marketCode);
            if (dto != null) {
                dto.setOutstandingClaims(count);
                dto.setOutstandingExposure(exposure != null ? exposure : BigDecimal.ZERO);
            }
        }

        return new ArrayList<>(byMarket.values());
    }
}
