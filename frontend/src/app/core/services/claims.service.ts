import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import {
  ApiResponse,
  ClaimDetail,
  ClaimDocument,
  ClaimStatus,
  ClaimSummary,
  ClaimType,
  CreateClaimPayload,
  PagedResponse,
  UserSummary,
} from '../models/claims.models';

export interface ClaimFilterParams {
  status?: ClaimStatus | '';
  marketCode?: string;
  claimType?: ClaimType | '';
  assignedToMe?: boolean;
  unassignedOnly?: boolean;
  search?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class ClaimsService {
  constructor(private readonly http: HttpClient) {}

  createClaim(payload: CreateClaimPayload): Observable<ClaimDetail> {
    return this.http
      .post<ApiResponse<ClaimDetail>>('/api/claims', payload)
      .pipe(map((res) => res.data));
  }

  listClaims(filters: ClaimFilterParams = {}): Observable<PagedResponse<ClaimSummary>> {
    let params = new HttpParams()
      .set('page', String(filters.page ?? 0))
      .set('size', String(filters.size ?? 10))
      .set('sortBy', filters.sortBy ?? 'createdAt')
      .set('sortDir', filters.sortDir ?? 'desc');

    if (filters.status) params = params.set('status', filters.status);
    if (filters.marketCode) params = params.set('marketCode', filters.marketCode);
    if (filters.claimType) params = params.set('claimType', filters.claimType);
    if (filters.assignedToMe) params = params.set('assignedToMe', 'true');
    if (filters.unassignedOnly) params = params.set('unassignedOnly', 'true');
    if (filters.search?.trim()) params = params.set('search', filters.search.trim());

    return this.http
      .get<ApiResponse<PagedResponse<ClaimSummary>>>('/api/claims', { params })
      .pipe(map((res) => res.data));
  }

  getMyClaims(page = 0, size = 10, status?: ClaimStatus | ''): Observable<PagedResponse<ClaimSummary>> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (status) params = params.set('status', status);
    return this.http
      .get<ApiResponse<PagedResponse<ClaimSummary>>>('/api/claims/my-claims', { params })
      .pipe(map((res) => res.data));
  }

  getClaimById(id: string): Observable<ClaimDetail> {
    return this.http
      .get<ApiResponse<ClaimDetail>>(`/api/claims/${id}`)
      .pipe(map((res) => res.data));
  }

  assignClaim(id: string, officerId?: string, notes?: string): Observable<ClaimDetail> {
    return this.http
      .post<ApiResponse<ClaimDetail>>(`/api/claims/${id}/assign`, { officerId, notes })
      .pipe(map((res) => res.data));
  }

  startReview(id: string, notes?: string): Observable<ClaimDetail> {
    return this.http
      .put<ApiResponse<ClaimDetail>>(`/api/claims/${id}/review`, { notes })
      .pipe(map((res) => res.data));
  }

  requestInformation(id: string, message: string): Observable<ClaimDetail> {
    return this.http
      .post<ApiResponse<ClaimDetail>>(`/api/claims/${id}/request-information`, { message })
      .pipe(map((res) => res.data));
  }

  respondToInfoRequest(id: string, message: string): Observable<ClaimDetail> {
    return this.http
      .post<ApiResponse<ClaimDetail>>(`/api/claims/${id}/respond`, { message })
      .pipe(map((res) => res.data));
  }

  makeDecision(
    id: string,
    payload: { decision: 'APPROVED' | 'REJECTED'; approvedAmount?: number; remarks: string }
  ): Observable<ClaimDetail> {
    return this.http
      .put<ApiResponse<ClaimDetail>>(`/api/claims/${id}/decision`, payload)
      .pipe(map((res) => res.data));
  }

  processSettlement(
    id: string,
    payload: {
      settlementAmount?: number;
      paymentMethod: string;
      paymentReference?: string;
      notes?: string;
    }
  ): Observable<ClaimDetail> {
    return this.http
      .post<ApiResponse<ClaimDetail>>(`/api/claims/${id}/settlement`, payload)
      .pipe(map((res) => res.data));
  }

  uploadDocument(id: string, file: File, description?: string): Observable<ClaimDocument> {
    const formData = new FormData();
    formData.append('file', file);
    if (description?.trim()) {
      formData.append('description', description.trim());
    }
    return this.http
      .post<ApiResponse<ClaimDocument>>(`/api/claims/${id}/documents`, formData)
      .pipe(map((res) => res.data));
  }

  downloadDocument(claimId: string, docId: string): Observable<Blob> {
    return this.http.get(`/api/claims/${claimId}/documents/${docId}`, {
      responseType: 'blob',
    });
  }

  listOfficers(marketCode?: string): Observable<UserSummary[]> {
    let params = new HttpParams();
    if (marketCode) params = params.set('marketCode', marketCode);
    return this.http
      .get<ApiResponse<UserSummary[]>>('/api/users/officers', { params })
      .pipe(map((res) => res.data));
  }
}
