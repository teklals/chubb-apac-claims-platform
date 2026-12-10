export type Role = 'CUSTOMER' | 'CLAIMS_OFFICER' | 'MANAGER';

export type ClaimType = 'MOTOR' | 'PROPERTY';

export type ClaimStatus =
  | 'SUBMITTED'
  | 'ASSIGNED'
  | 'UNDER_REVIEW'
  | 'MORE_INFO_REQUIRED'
  | 'APPROVED'
  | 'REJECTED'
  | 'SETTLED';

export interface ApacMarketOption {
  code: string;
  country: string;
  currency: string;
}

export const APAC_MARKETS: ApacMarketOption[] = [
  { code: 'SG', country: 'Singapore', currency: 'SGD' },
  { code: 'HK', country: 'Hong Kong', currency: 'HKD' },
  { code: 'AU', country: 'Australia', currency: 'AUD' },
  { code: 'JP', country: 'Japan', currency: 'JPY' },
  { code: 'TH', country: 'Thailand', currency: 'THB' },
  { code: 'MY', country: 'Malaysia', currency: 'MYR' },
];

export const CLAIM_STATUSES: ClaimStatus[] = [
  'SUBMITTED',
  'ASSIGNED',
  'UNDER_REVIEW',
  'MORE_INFO_REQUIRED',
  'APPROVED',
  'REJECTED',
  'SETTLED',
];

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
  errors?: Record<string, string>;
  timestamp: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserSummary {
  id: string;
  email: string;
  fullName: string;
  role: Role;
  marketCode: string;
  phone?: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMs: number;
  user: UserSummary;
}

export interface ClaimSummary {
  id: string;
  claimNumber: string;
  policyNumber: string;
  claimType: ClaimType;
  status: ClaimStatus;
  marketCode: string;
  currency: string;
  incidentDate: string;
  incidentLocation: string;
  estimatedAmount: number;
  approvedAmount?: number;
  settledAmount?: number;
  customerId: string;
  customerName: string;
  assignedOfficerId?: string;
  assignedOfficerName?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ClaimDocument {
  id: string;
  fileName: string;
  contentType: string;
  fileSize: number;
  description?: string;
  uploadedByName: string;
  uploadedById: string;
  uploadedAt: string;
}

export interface ClaimHistory {
  id: string;
  previousStatus?: ClaimStatus;
  newStatus: ClaimStatus;
  action: string;
  remarks?: string;
  changedByName: string;
  changedByRole: string;
  changedAt: string;
}

export interface ClaimDecisionSummary {
  id: string;
  decisionType: 'APPROVED' | 'REJECTED' | 'MORE_INFO_REQUIRED';
  approvedAmount?: number;
  remarks: string;
  officerName: string;
  decidedAt: string;
}

export interface ClaimSettlementSummary {
  id: string;
  settlementAmount: number;
  currency: string;
  paymentReference: string;
  paymentMethod: string;
  notes?: string;
  settledByName: string;
  settledAt: string;
}

export interface ClaimDetail extends ClaimSummary {
  description: string;
  vehicleRegistration?: string;
  propertyAddress?: string;
  infoRequestMessage?: string;
  customerEmail: string;
  assignedOfficerEmail?: string;
  closedAt?: string;
  documents: ClaimDocument[];
  history: ClaimHistory[];
  decisions: ClaimDecisionSummary[];
  settlement?: ClaimSettlementSummary;
}

export interface CreateClaimPayload {
  policyNumber: string;
  claimType: ClaimType;
  marketCode: string;
  incidentDate: string;
  incidentLocation: string;
  description: string;
  vehicleRegistration?: string;
  propertyAddress?: string;
  estimatedAmount: number;
}

export interface MarketLiability {
  marketCode: string;
  countryName: string;
  currency: string;
  totalClaims: number;
  outstandingClaims: number;
  outstandingExposure: number;
}

export interface DashboardSummary {
  role: Role;
  totalClaims?: number;
  pendingClaims?: number;
  approvedClaims?: number;
  settledClaims?: number;
  rejectedClaims?: number;
  unassignedClaims?: number;
  assignedClaims?: number;
  pendingReviews?: number;
  additionalInfoRequests?: number;
  completedClaims?: number;
  totalOutstandingClaims?: number;
  averageProcessingTimeHours?: number;
  totalOutstandingLiability?: number;
  claimsByStatus?: Record<ClaimStatus, number>;
  claimsByMarket?: MarketLiability[];
}

export interface OfficerWorkload {
  officerId: string;
  officerName: string;
  officerEmail: string;
  marketCode: string;
  assignedCount: number;
  underReviewCount: number;
  moreInfoCount: number;
  completedCount: number;
  activeWorkloadCount: number;
}

export interface LiabilityExposure {
  totalOutstandingClaims: number;
  totalNominalExposure: number;
  byMarket: MarketLiability[];
  byClaimType: {
    claimType: ClaimType;
    outstandingClaims: number;
    outstandingExposure: number;
  }[];
  countsByStatus: Record<ClaimStatus, number>;
}

export interface NotificationItem {
  id: string;
  eventId: string;
  eventType: string;
  claimId?: string;
  claimNumber?: string;
  title: string;
  message: string;
  channel: string;
  read: boolean;
  createdAt: string;
}
