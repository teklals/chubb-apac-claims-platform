import { Component, OnInit } from '@angular/core';
import { CommonModule, DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import {
  APAC_MARKETS,
  CLAIM_STATUSES,
  ClaimStatus,
  ClaimSummary,
  ClaimType,
  DashboardSummary,
  LiabilityExposure,
  OfficerWorkload,
} from '../../../core/models/claims.models';
import { ClaimsService } from '../../../core/services/claims.service';
import { DashboardService } from '../../../core/services/dashboard.service';
import { MetricCardComponent } from '../../../shared/components/metric-card/metric-card.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-manager-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    DecimalPipe,
    FormsModule,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatTableModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatProgressBarModule,
    MatProgressSpinnerModule,
    MetricCardComponent,
    StatusBadgeComponent,
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1 class="page-title">APAC Regional Claims Executive Dashboard</h1>
          <p class="page-subtitle">
            Real-time portfolio visibility across 6 APAC markets, officer workload, and outstanding liability exposure.
          </p>
        </div>
      </div>

      @if (summary) {
        <div class="kpi-grid">
          <app-metric-card
            label="Total Claims"
            [value]="summary.totalClaims ?? 0"
            icon="analytics"
            accentColor="#0c1f3f"
            iconBg="#e2e8f0"
          ></app-metric-card>
          <app-metric-card
            label="Total Outstanding"
            [value]="summary.totalOutstandingClaims ?? 0"
            icon="pending_actions"
            accentColor="#d97706"
            iconBg="#fef3c7"
            hint="Open claims excluding Rejected & Settled"
          ></app-metric-card>
          <app-metric-card
            label="Avg Processing Time"
            [value]="(summary.averageProcessingTimeHours ?? 0) + ' hrs'"
            icon="schedule"
            accentColor="#005eb8"
            iconBg="#e0f2fe"
            hint="Submission to final closure"
          ></app-metric-card>
          <app-metric-card
            label="Active Officers"
            [value]="workload.length"
            icon="groups"
            accentColor="#15803d"
            iconBg="#dcfce7"
          ></app-metric-card>
        </div>
      }

      <div class="analytics-grid">
        @if (summary?.claimsByStatus) {
          <div class="surface-card panel-card">
            <h3>Claims by Lifecycle Status</h3>
            <div class="status-bars">
              @for (s of statuses; track s) {
                <div class="bar-row">
                  <div class="bar-label">
                    <app-status-badge [status]="s"></app-status-badge>
                    <strong>{{ getStatusCount(s) }}</strong>
                  </div>
                  <mat-progress-bar
                    mode="determinate"
                    [value]="getStatusPct(s)"
                  ></mat-progress-bar>
                </div>
              }
            </div>
          </div>
        }

        @if (liability) {
          <div class="surface-card panel-card">
            <h3>Outstanding Liability Exposure by APAC Market</h3>
            <p class="panel-note">Itemized per local settlement currency (no unadjusted cross-FX summation).</p>
            <div class="table-responsive">
              <table mat-table [dataSource]="liability.byMarket" class="full-width">
                <ng-container matColumnDef="market">
                  <th mat-header-cell *matHeaderCellDef>Market</th>
                  <td mat-cell *matCellDef="let m">
                    <strong>{{ m.countryName }}</strong> ({{ m.marketCode }})
                  </td>
                </ng-container>
                <ng-container matColumnDef="total">
                  <th mat-header-cell *matHeaderCellDef>Total</th>
                  <td mat-cell *matCellDef="let m">{{ m.totalClaims }}</td>
                </ng-container>
                <ng-container matColumnDef="open">
                  <th mat-header-cell *matHeaderCellDef>Open</th>
                  <td mat-cell *matCellDef="let m">{{ m.outstandingClaims }}</td>
                </ng-container>
                <ng-container matColumnDef="exposure">
                  <th mat-header-cell *matHeaderCellDef>Exposure</th>
                  <td mat-cell *matCellDef="let m" class="exposure-cell">
                    <strong>{{ m.outstandingExposure | number: '1.2-2' }}</strong> {{ m.currency }}
                  </td>
                </ng-container>

                <tr mat-header-row *matHeaderRowDef="marketCols"></tr>
                <tr mat-row *matRowDef="let row; columns: marketCols"></tr>
              </table>
            </div>
          </div>
        }
      </div>

      <div class="surface-card panel-card section-gap">
        <h3>Team Workload &amp; Performance</h3>
        <div class="table-responsive">
          <table mat-table [dataSource]="workload" class="full-width">
            <ng-container matColumnDef="officerName">
              <th mat-header-cell *matHeaderCellDef>Officer</th>
              <td mat-cell *matCellDef="let w">
                <strong>{{ w.officerName }}</strong>
                <div class="sub-text">{{ w.officerEmail }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="marketCode">
              <th mat-header-cell *matHeaderCellDef>Market</th>
              <td mat-cell *matCellDef="let w">{{ w.marketCode }}</td>
            </ng-container>
            <ng-container matColumnDef="assignedCount">
              <th mat-header-cell *matHeaderCellDef>Assigned</th>
              <td mat-cell *matCellDef="let w">{{ w.assignedCount }}</td>
            </ng-container>
            <ng-container matColumnDef="underReviewCount">
              <th mat-header-cell *matHeaderCellDef>Under Review</th>
              <td mat-cell *matCellDef="let w">{{ w.underReviewCount }}</td>
            </ng-container>
            <ng-container matColumnDef="moreInfoCount">
              <th mat-header-cell *matHeaderCellDef>More Info</th>
              <td mat-cell *matCellDef="let w">{{ w.moreInfoCount }}</td>
            </ng-container>
            <ng-container matColumnDef="activeWorkloadCount">
              <th mat-header-cell *matHeaderCellDef>Active Load</th>
              <td mat-cell *matCellDef="let w"><strong>{{ w.activeWorkloadCount }}</strong></td>
            </ng-container>
            <ng-container matColumnDef="completedCount">
              <th mat-header-cell *matHeaderCellDef>Completed</th>
              <td mat-cell *matCellDef="let w">{{ w.completedCount }}</td>
            </ng-container>

            <tr mat-header-row *matHeaderRowDef="workloadCols"></tr>
            <tr mat-row *matRowDef="let row; columns: workloadCols"></tr>
          </table>
        </div>
      </div>

      <div class="surface-card panel-card section-gap">
        <div class="explorer-header">
          <h3>Regional Claims Explorer</h3>
          <div class="filters-row">
            <mat-form-field appearance="outline">
              <mat-label>Market</mat-label>
              <mat-select [(ngModel)]="marketFilter" (selectionChange)="onFilterChange()">
                <mat-option value="">All Markets</mat-option>
                @for (m of markets; track m.code) {
                  <mat-option [value]="m.code">{{ m.code }} - {{ m.country }}</mat-option>
                }
              </mat-select>
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Status</mat-label>
              <mat-select [(ngModel)]="statusFilter" (selectionChange)="onFilterChange()">
                <mat-option value="">All Statuses</mat-option>
                @for (s of statuses; track s) {
                  <mat-option [value]="s">{{ s.replace('_', ' ') }}</mat-option>
                }
              </mat-select>
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Type</mat-label>
              <mat-select [(ngModel)]="typeFilter" (selectionChange)="onFilterChange()">
                <mat-option value="">All Types</mat-option>
                <mat-option value="MOTOR">MOTOR</mat-option>
                <mat-option value="PROPERTY">PROPERTY</mat-option>
              </mat-select>
            </mat-form-field>
          </div>
        </div>

        @if (loadingClaims) {
          <div class="spinner-box"><mat-spinner diameter="32"></mat-spinner></div>
        } @else {
          <div class="table-responsive">
            <table mat-table [dataSource]="claims" class="full-width">
              <ng-container matColumnDef="claimNumber">
                <th mat-header-cell *matHeaderCellDef>Claim #</th>
                <td mat-cell *matCellDef="let c">
                  <a class="claim-link" [routerLink]="['/claims', c.id]">{{ c.claimNumber }}</a>
                  <div class="sub-text">{{ c.policyNumber }}</div>
                </td>
              </ng-container>
              <ng-container matColumnDef="marketCode">
                <th mat-header-cell *matHeaderCellDef>Market / Type</th>
                <td mat-cell *matCellDef="let c">
                  {{ c.marketCode }} &bull; {{ c.claimType }}
                </td>
              </ng-container>
              <ng-container matColumnDef="customerName">
                <th mat-header-cell *matHeaderCellDef>Claimant</th>
                <td mat-cell *matCellDef="let c">{{ c.customerName }}</td>
              </ng-container>
              <ng-container matColumnDef="officer">
                <th mat-header-cell *matHeaderCellDef>Officer</th>
                <td mat-cell *matCellDef="let c">{{ c.assignedOfficerName || 'Unassigned' }}</td>
              </ng-container>
              <ng-container matColumnDef="amount">
                <th mat-header-cell *matHeaderCellDef>Estimated</th>
                <td mat-cell *matCellDef="let c">{{ c.estimatedAmount | number: '1.2-2' }} {{ c.currency }}</td>
              </ng-container>
              <ng-container matColumnDef="status">
                <th mat-header-cell *matHeaderCellDef>Status</th>
                <td mat-cell *matCellDef="let c">
                  <app-status-badge [status]="c.status"></app-status-badge>
                </td>
              </ng-container>
              <ng-container matColumnDef="updatedAt">
                <th mat-header-cell *matHeaderCellDef>Updated</th>
                <td mat-cell *matCellDef="let c">{{ c.updatedAt | date: 'shortDate' }}</td>
              </ng-container>

              <tr mat-header-row *matHeaderRowDef="claimCols"></tr>
              <tr mat-row *matRowDef="let row; columns: claimCols"></tr>
            </table>
          </div>

          <mat-paginator
            [length]="totalElements"
            [pageSize]="pageSize"
            [pageIndex]="pageIndex"
            [pageSizeOptions]="[5, 10, 25]"
            (page)="onPage($event)"
          ></mat-paginator>
        }
      </div>
    </div>
  `,
  styles: [`
    .analytics-grid { display: grid; grid-template-columns: 0.9fr 1.1fr; gap: 20px; }
    .panel-card { padding: 20px 22px; }
    .panel-card h3 { margin: 0 0 12px; font-size: 1.05rem; color: #0c1f3f; }
    .panel-note { margin: -6px 0 12px; font-size: 0.8rem; color: #64748b; }
    .section-gap { margin-top: 20px; }
    .status-bars { display: flex; flex-direction: column; gap: 12px; }
    .bar-row { display: flex; flex-direction: column; gap: 6px; }
    .bar-label { display: flex; justify-content: space-between; align-items: center; }
    .exposure-cell { text-align: right; white-space: nowrap; }
    .explorer-header { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px; margin-bottom: 12px; }
    .filters-row { display: flex; flex-wrap: wrap; gap: 10px; }
    .filters-row mat-form-field { width: 165px; margin-bottom: -1.25em; }
    .claim-link { color: #005eb8; font-weight: 600; text-decoration: none; }
    .claim-link:hover { text-decoration: underline; }
    .sub-text { font-size: 0.78rem; color: #64748b; }
    .spinner-box { display: flex; justify-content: center; padding: 36px; }
    @media (max-width: 960px) { .analytics-grid { grid-template-columns: 1fr; } }
  `],
})
export class ManagerDashboardComponent implements OnInit {
  summary?: DashboardSummary;
  liability?: LiabilityExposure;
  workload: OfficerWorkload[] = [];
  claims: ClaimSummary[] = [];

  markets = APAC_MARKETS;
  statuses = CLAIM_STATUSES;
  marketFilter = '';
  statusFilter: ClaimStatus | '' = '';
  typeFilter: ClaimType | '' = '';

  marketCols = ['market', 'total', 'open', 'exposure'];
  workloadCols = [
    'officerName',
    'marketCode',
    'assignedCount',
    'underReviewCount',
    'moreInfoCount',
    'activeWorkloadCount',
    'completedCount',
  ];
  claimCols = ['claimNumber', 'marketCode', 'customerName', 'officer', 'amount', 'status', 'updatedAt'];

  loadingClaims = true;
  pageIndex = 0;
  pageSize = 10;
  totalElements = 0;

  constructor(
    private readonly dashboardService: DashboardService,
    private readonly claimsService: ClaimsService
  ) {}

  ngOnInit(): void {
    this.dashboardService.getSummary().subscribe({ next: (s) => (this.summary = s) });
    this.dashboardService.getLiability().subscribe({ next: (l) => (this.liability = l) });
    this.dashboardService.getWorkload().subscribe({ next: (w) => (this.workload = w) });
    this.loadClaims();
  }

  getStatusCount(status: ClaimStatus): number {
    return this.summary?.claimsByStatus?.[status] ?? 0;
  }

  getStatusPct(status: ClaimStatus): number {
    const total = this.summary?.totalClaims ?? 0;
    if (!total) return 0;
    return Math.round((this.getStatusCount(status) / total) * 100);
  }

  onFilterChange(): void {
    this.pageIndex = 0;
    this.loadClaims();
  }

  onPage(event: PageEvent): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadClaims();
  }

  loadClaims(): void {
    this.loadingClaims = true;
    this.claimsService
      .listClaims({
        marketCode: this.marketFilter || undefined,
        status: this.statusFilter || undefined,
        claimType: this.typeFilter || undefined,
        page: this.pageIndex,
        size: this.pageSize,
      })
      .subscribe({
        next: (page) => {
          this.claims = page.content;
          this.totalElements = page.totalElements;
          this.loadingClaims = false;
        },
        error: () => (this.loadingClaims = false),
      });
  }
}
