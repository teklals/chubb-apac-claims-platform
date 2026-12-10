import { Component, OnInit } from '@angular/core';
import { CommonModule, DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import {
  CLAIM_STATUSES,
  ClaimStatus,
  ClaimSummary,
  DashboardSummary,
} from '../../../core/models/claims.models';
import { ClaimsService } from '../../../core/services/claims.service';
import { DashboardService } from '../../../core/services/dashboard.service';
import { MetricCardComponent } from '../../../shared/components/metric-card/metric-card.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-customer-dashboard',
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
    MatSelectModule,
    MatFormFieldModule,
    MatProgressSpinnerModule,
    MetricCardComponent,
    StatusBadgeComponent,
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1 class="page-title">My Claims Dashboard</h1>
          <p class="page-subtitle">Submit motor &amp; property incidents, track live status, and upload documents.</p>
        </div>
        <a mat-flat-button color="primary" routerLink="/customer/submit-claim">
          <mat-icon>add</mat-icon>
          Submit New Claim
        </a>
      </div>

      @if (summary) {
        <div class="kpi-grid">
          <app-metric-card
            label="Total Claims"
            [value]="summary.totalClaims ?? 0"
            icon="folder_open"
            accentColor="#005eb8"
            iconBg="#e0f2fe"
          ></app-metric-card>
          <app-metric-card
            label="Pending Claims"
            [value]="summary.pendingClaims ?? 0"
            icon="hourglass_top"
            accentColor="#d97706"
            iconBg="#fef3c7"
          ></app-metric-card>
          <app-metric-card
            label="Approved / Settled"
            [value]="summary.approvedClaims ?? 0"
            icon="verified"
            accentColor="#15803d"
            iconBg="#dcfce7"
          ></app-metric-card>
          <app-metric-card
            label="Rejected Claims"
            [value]="summary.rejectedClaims ?? 0"
            icon="cancel"
            accentColor="#b91c1c"
            iconBg="#fee2e2"
          ></app-metric-card>
        </div>
      }

      <div class="surface-card table-card">
        <div class="table-toolbar">
          <h2>My Submitted Claims</h2>
          <mat-form-field appearance="outline" class="filter-field">
            <mat-label>Filter by Status</mat-label>
            <mat-select [(ngModel)]="statusFilter" (selectionChange)="onFilterChange()">
              <mat-option value="">All Statuses</mat-option>
              @for (s of statuses; track s) {
                <mat-option [value]="s">{{ s.replace('_', ' ') }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
        </div>

        @if (loading) {
          <div class="spinner-box"><mat-spinner diameter="36"></mat-spinner></div>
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

              <ng-container matColumnDef="claimType">
                <th mat-header-cell *matHeaderCellDef>Type / Market</th>
                <td mat-cell *matCellDef="let c">
                  <strong>{{ c.claimType }}</strong>
                  <div class="sub-text">{{ c.marketCode }} ({{ c.currency }})</div>
                </td>
              </ng-container>

              <ng-container matColumnDef="incidentDate">
                <th mat-header-cell *matHeaderCellDef>Incident</th>
                <td mat-cell *matCellDef="let c">
                  {{ c.incidentDate | date: 'mediumDate' }}
                  <div class="sub-text">{{ c.incidentLocation }}</div>
                </td>
              </ng-container>

              <ng-container matColumnDef="estimatedAmount">
                <th mat-header-cell *matHeaderCellDef>Amount</th>
                <td mat-cell *matCellDef="let c">
                  {{ c.estimatedAmount | number: '1.2-2' }} {{ c.currency }}
                  @if (c.approvedAmount) {
                    <div class="sub-text approved-text">
                      Approved: {{ c.approvedAmount | number: '1.2-2' }} {{ c.currency }}
                    </div>
                  }
                </td>
              </ng-container>

              <ng-container matColumnDef="status">
                <th mat-header-cell *matHeaderCellDef>Status</th>
                <td mat-cell *matCellDef="let c">
                  <app-status-badge [status]="c.status"></app-status-badge>
                </td>
              </ng-container>

              <ng-container matColumnDef="actions">
                <th mat-header-cell *matHeaderCellDef></th>
                <td mat-cell *matCellDef="let c" class="actions-cell">
                  <a mat-stroked-button color="primary" [routerLink]="['/claims', c.id]">
                    {{ c.status === 'MORE_INFO_REQUIRED' ? 'Respond Now' : 'Track Claim' }}
                  </a>
                </td>
              </ng-container>

              <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
              <tr mat-row *matRowDef="let row; columns: displayedColumns"></tr>
            </table>
          </div>

          @if (claims.length === 0) {
            <div class="empty-state">
              No claims found. Click <strong>Submit New Claim</strong> to report an incident.
            </div>
          }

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
    .table-card { padding: 20px; }
    .table-toolbar {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      margin-bottom: 12px;
    }
    .table-toolbar h2 { margin: 0; font-size: 1.15rem; font-weight: 600; }
    .filter-field { width: 220px; margin-bottom: -1.25em; }
    .claim-link { color: #005eb8; font-weight: 600; text-decoration: none; }
    .claim-link:hover { text-decoration: underline; }
    .sub-text { font-size: 0.78rem; color: #64748b; }
    .approved-text { color: #15803d; font-weight: 500; }
    .actions-cell { text-align: right; }
    .spinner-box { display: flex; justify-content: center; padding: 48px; }
  `],
})
export class CustomerDashboardComponent implements OnInit {
  summary?: DashboardSummary;
  claims: ClaimSummary[] = [];
  statuses = CLAIM_STATUSES;
  statusFilter: ClaimStatus | '' = '';
  displayedColumns = ['claimNumber', 'claimType', 'incidentDate', 'estimatedAmount', 'status', 'actions'];

  loading = true;
  pageIndex = 0;
  pageSize = 10;
  totalElements = 0;

  constructor(
    private readonly dashboardService: DashboardService,
    private readonly claimsService: ClaimsService
  ) {}

  ngOnInit(): void {
    this.dashboardService.getSummary().subscribe({
      next: (s) => (this.summary = s),
    });
    this.loadClaims();
  }

  loadClaims(): void {
    this.loading = true;
    this.claimsService.getMyClaims(this.pageIndex, this.pageSize, this.statusFilter).subscribe({
      next: (page) => {
        this.claims = page.content;
        this.totalElements = page.totalElements;
        this.loading = false;
      },
      error: () => (this.loading = false),
    });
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
}
