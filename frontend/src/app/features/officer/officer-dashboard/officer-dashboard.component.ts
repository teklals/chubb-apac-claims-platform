import { Component, OnInit } from '@angular/core';
import { CommonModule, DatePipe, DecimalPipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import {
  APAC_MARKETS,
  CLAIM_STATUSES,
  ClaimStatus,
  ClaimSummary,
  DashboardSummary,
  OfficerWorkload,
} from '../../../core/models/claims.models';
import { ClaimsService } from '../../../core/services/claims.service';
import { DashboardService } from '../../../core/services/dashboard.service';
import { MetricCardComponent } from '../../../shared/components/metric-card/metric-card.component';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-officer-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    DecimalPipe,
    FormsModule,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatTabsModule,
    MatTableModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatProgressSpinnerModule,
    MatSnackBarModule,
    MetricCardComponent,
    StatusBadgeComponent,
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1 class="page-title">Claims Officer Workbench</h1>
          <p class="page-subtitle">Pick up incoming claims, conduct assessments, and process settlements.</p>
        </div>
      </div>

      @if (summary) {
        <div class="kpi-grid">
          <app-metric-card
            label="Unassigned Queue"
            [value]="summary.unassignedClaims ?? 0"
            icon="inbox"
            accentColor="#0369a1"
            iconBg="#e0f2fe"
          ></app-metric-card>
          <app-metric-card
            label="My Assigned"
            [value]="summary.assignedClaims ?? 0"
            icon="assignment_ind"
            accentColor="#6d28d9"
            iconBg="#ede9fe"
          ></app-metric-card>
          <app-metric-card
            label="Pending Reviews"
            [value]="summary.pendingReviews ?? 0"
            icon="rate_review"
            accentColor="#d97706"
            iconBg="#fef3c7"
          ></app-metric-card>
          <app-metric-card
            label="Info Requests"
            [value]="summary.additionalInfoRequests ?? 0"
            icon="help_outline"
            accentColor="#c2410c"
            iconBg="#ffedd5"
          ></app-metric-card>
          <app-metric-card
            label="Completed Claims"
            [value]="summary.completedClaims ?? 0"
            icon="task_alt"
            accentColor="#15803d"
            iconBg="#dcfce7"
          ></app-metric-card>
        </div>
      }

      <div class="surface-card workbench-card">
        <mat-tab-group [(selectedIndex)]="activeTab" (selectedIndexChange)="onTabChange($event)">
          <mat-tab label="Incoming Unassigned Queue"></mat-tab>
          <mat-tab label="My Assigned Claims"></mat-tab>
          <mat-tab label="All Claims"></mat-tab>
          <mat-tab label="Team Workload"></mat-tab>
        </mat-tab-group>

        @if (activeTab < 3) {
          <div class="filters-bar">
            <mat-form-field appearance="outline" class="search-field">
              <mat-label>Search Claim #, Policy, Location</mat-label>
              <input matInput [(ngModel)]="searchQuery" (keyup.enter)="reloadClaims()" />
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Market</mat-label>
              <mat-select [(ngModel)]="marketFilter" (selectionChange)="onFilterChange()">
                <mat-option value="">All Markets</mat-option>
                @for (m of markets; track m.code) {
                  <mat-option [value]="m.code">{{ m.code }} - {{ m.country }}</mat-option>
                }
              </mat-select>
            </mat-form-field>

            @if (activeTab === 2) {
              <mat-form-field appearance="outline">
                <mat-label>Status</mat-label>
                <mat-select [(ngModel)]="statusFilter" (selectionChange)="onFilterChange()">
                  <mat-option value="">All Statuses</mat-option>
                  @for (s of statuses; track s) {
                    <mat-option [value]="s">{{ s.replace('_', ' ') }}</mat-option>
                  }
                </mat-select>
              </mat-form-field>
            }

            <button mat-stroked-button color="primary" (click)="onFilterChange()">
              <mat-icon>search</mat-icon> Search
            </button>
          </div>

          @if (loading) {
            <div class="spinner-box"><mat-spinner diameter="36"></mat-spinner></div>
          } @else {
            <div class="table-responsive">
              <table mat-table [dataSource]="claims" class="full-width">
                <ng-container matColumnDef="claimNumber">
                  <th mat-header-cell *matHeaderCellDef>Claim #</th>
                  <td mat-cell *matCellDef="let c">
                    <a class="claim-link" [routerLink]="['/officer/review', c.id]">{{ c.claimNumber }}</a>
                    <div class="sub-text">{{ c.policyNumber }}</div>
                  </td>
                </ng-container>

                <ng-container matColumnDef="customer">
                  <th mat-header-cell *matHeaderCellDef>Claimant</th>
                  <td mat-cell *matCellDef="let c">
                    {{ c.customerName }}
                    <div class="sub-text">{{ c.claimType }} &bull; {{ c.marketCode }}</div>
                  </td>
                </ng-container>

                <ng-container matColumnDef="amount">
                  <th mat-header-cell *matHeaderCellDef>Estimated</th>
                  <td mat-cell *matCellDef="let c">
                    {{ c.estimatedAmount | number: '1.2-2' }} {{ c.currency }}
                  </td>
                </ng-container>

                <ng-container matColumnDef="officer">
                  <th mat-header-cell *matHeaderCellDef>Assigned To</th>
                  <td mat-cell *matCellDef="let c">
                    {{ c.assignedOfficerName || 'Unassigned' }}
                  </td>
                </ng-container>

                <ng-container matColumnDef="status">
                  <th mat-header-cell *matHeaderCellDef>Status</th>
                  <td mat-cell *matCellDef="let c">
                    <app-status-badge [status]="c.status"></app-status-badge>
                  </td>
                </ng-container>

                <ng-container matColumnDef="createdAt">
                  <th mat-header-cell *matHeaderCellDef>Submitted</th>
                  <td mat-cell *matCellDef="let c">{{ c.createdAt | date: 'shortDate' }}</td>
                </ng-container>

                <ng-container matColumnDef="actions">
                  <th mat-header-cell *matHeaderCellDef></th>
                  <td mat-cell *matCellDef="let c" class="actions-cell">
                    @if (c.status === 'SUBMITTED') {
                      <button mat-flat-button color="primary" (click)="pickUpClaim(c)">
                        Pick Up
                      </button>
                    } @else {
                      <a mat-stroked-button color="primary" [routerLink]="['/officer/review', c.id]">
                        Open Review
                      </a>
                    }
                  </td>
                </ng-container>

                <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
                <tr mat-row *matRowDef="let row; columns: displayedColumns"></tr>
              </table>
            </div>

            @if (claims.length === 0) {
              <div class="empty-state">No claims match the current queue filter.</div>
            }

            <mat-paginator
              [length]="totalElements"
              [pageSize]="pageSize"
              [pageIndex]="pageIndex"
              [pageSizeOptions]="[5, 10, 25]"
              (page)="onPage($event)"
            ></mat-paginator>
          }
        } @else {
          <div class="workload-section">
            <div class="table-responsive">
              <table mat-table [dataSource]="workload" class="full-width">
                <ng-container matColumnDef="officerName">
                  <th mat-header-cell *matHeaderCellDef>Claims Officer</th>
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
                  <th mat-header-cell *matHeaderCellDef>Total Active</th>
                  <td mat-cell *matCellDef="let w"><strong>{{ w.activeWorkloadCount }}</strong></td>
                </ng-container>
                <ng-container matColumnDef="completedCount">
                  <th mat-header-cell *matHeaderCellDef>Completed</th>
                  <td mat-cell *matCellDef="let w">{{ w.completedCount }}</td>
                </ng-container>

                <tr mat-header-row *matHeaderRowDef="workloadColumns"></tr>
                <tr mat-row *matRowDef="let row; columns: workloadColumns"></tr>
              </table>
            </div>
          </div>
        }
      </div>
    </div>
  `,
  styles: [`
    .workbench-card { padding: 12px 20px 20px; }
    .filters-bar {
      display: flex;
      flex-wrap: wrap;
      gap: 12px;
      align-items: center;
      margin: 18px 0 8px;
    }
    .filters-bar mat-form-field { margin-bottom: -1.25em; }
    .search-field { flex: 1; min-width: 220px; }
    .claim-link { color: #005eb8; font-weight: 600; text-decoration: none; }
    .claim-link:hover { text-decoration: underline; }
    .sub-text { font-size: 0.78rem; color: #64748b; }
    .actions-cell { text-align: right; }
    .workload-section { padding-top: 18px; }
    .spinner-box { display: flex; justify-content: center; padding: 48px; }
  `],
})
export class OfficerDashboardComponent implements OnInit {
  summary?: DashboardSummary;
  claims: ClaimSummary[] = [];
  workload: OfficerWorkload[] = [];

  markets = APAC_MARKETS;
  statuses = CLAIM_STATUSES;
  activeTab = 0;
  searchQuery = '';
  marketFilter = '';
  statusFilter: ClaimStatus | '' = '';

  displayedColumns = ['claimNumber', 'customer', 'amount', 'officer', 'status', 'createdAt', 'actions'];
  workloadColumns = [
    'officerName',
    'marketCode',
    'assignedCount',
    'underReviewCount',
    'moreInfoCount',
    'activeWorkloadCount',
    'completedCount',
  ];

  loading = true;
  pageIndex = 0;
  pageSize = 10;
  totalElements = 0;

  constructor(
    private readonly dashboardService: DashboardService,
    private readonly claimsService: ClaimsService,
    private readonly snackBar: MatSnackBar,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.loadSummary();
    this.reloadClaims();
  }

  loadSummary(): void {
    this.dashboardService.getSummary().subscribe({ next: (s) => (this.summary = s) });
  }

  onTabChange(idx: number): void {
    this.activeTab = idx;
    this.pageIndex = 0;
    if (idx === 3) {
      this.dashboardService.getWorkload().subscribe({ next: (w) => (this.workload = w) });
    } else {
      this.reloadClaims();
    }
  }

  onFilterChange(): void {
    this.pageIndex = 0;
    this.reloadClaims();
  }

  onPage(event: PageEvent): void {
    this.pageIndex = event.pageIndex;
    this.pageSize = event.pageSize;
    this.reloadClaims();
  }

  reloadClaims(): void {
    this.loading = true;
    const filters = {
      page: this.pageIndex,
      size: this.pageSize,
      marketCode: this.marketFilter || undefined,
      search: this.searchQuery || undefined,
      unassignedOnly: this.activeTab === 0,
      assignedToMe: this.activeTab === 1,
      status: this.activeTab === 2 ? this.statusFilter : undefined,
    };

    this.claimsService.listClaims(filters).subscribe({
      next: (page) => {
        this.claims = page.content;
        this.totalElements = page.totalElements;
        this.loading = false;
      },
      error: () => (this.loading = false),
    });
  }

  pickUpClaim(claim: ClaimSummary): void {
    this.claimsService.assignClaim(claim.id, undefined, 'Picked up from incoming queue').subscribe({
      next: (updated) => {
        this.snackBar.open(`Assigned ${updated.claimNumber} to you`, 'Close', { duration: 3000 });
        this.router.navigate(['/officer/review', updated.id]);
      },
      error: (err) => {
        this.snackBar.open(err?.error?.message || 'Could not pick up claim', 'Close', { duration: 3500 });
      },
    });
  }
}
