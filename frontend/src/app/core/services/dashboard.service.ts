import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import {
  ApiResponse,
  DashboardSummary,
  LiabilityExposure,
  OfficerWorkload,
} from '../models/claims.models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  constructor(private readonly http: HttpClient) {}

  getSummary(): Observable<DashboardSummary> {
    return this.http
      .get<ApiResponse<DashboardSummary>>('/api/dashboard/summary')
      .pipe(map((res) => res.data));
  }

  getWorkload(): Observable<OfficerWorkload[]> {
    return this.http
      .get<ApiResponse<OfficerWorkload[]>>('/api/dashboard/workload')
      .pipe(map((res) => res.data));
  }

  getLiability(): Observable<LiabilityExposure> {
    return this.http
      .get<ApiResponse<LiabilityExposure>>('/api/dashboard/liability')
      .pipe(map((res) => res.data));
  }
}
