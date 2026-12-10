import { Component, OnInit } from '@angular/core';
import { CommonModule, DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ClaimDetail } from '../../../core/models/claims.models';
import { AuthService } from '../../../core/services/auth.service';
import { ClaimsService } from '../../../core/services/claims.service';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { ClaimTimelineComponent } from '../../../shared/components/claim-timeline/claim-timeline.component';
import { DocumentUploadComponent } from '../../../shared/components/document-upload/document-upload.component';

@Component({
  selector: 'app-claim-tracking',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    DecimalPipe,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSnackBarModule,
    StatusBadgeComponent,
    ClaimTimelineComponent,
    DocumentUploadComponent,
  ],
  template: `
    <div class="page-container">
      @if (loading) {
        <div class="spinner-box"><mat-spinner diameter="40"></mat-spinner></div>
      } @else if (claim) {
        <div class="page-header">
          <div>
            <div class="header-top">
              <h1 class="page-title">{{ claim.claimNumber }}</h1>
              <app-status-badge [status]="claim.status"></app-status-badge>
            </div>
            <p class="page-subtitle">
              Policy {{ claim.policyNumber }} &bull; {{ claim.claimType }} Claim &bull;
              {{ claim.marketCode }} ({{ claim.currency }})
            </p>
          </div>
          <a mat-stroked-button [routerLink]="backRoute">
            <mat-icon>arrow_back</mat-icon>
            Back
          </a>
        </div>

        @if (claim.status === 'MORE_INFO_REQUIRED' && isCustomer) {
          <div class="info-alert surface-card">
            <div class="alert-title">
              <mat-icon>warning_amber</mat-icon>
              Additional Information Requested by Claims Officer
            </div>
            <p class="alert-msg">{{ claim.infoRequestMessage }}</p>
            <form [formGroup]="respondForm" (ngSubmit)="submitInfoResponse()" class="respond-form">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Your Response</mat-label>
                <textarea matInput rows="2" formControlName="message" placeholder="Provide requested details or explain uploaded documents..."></textarea>
              </mat-form-field>
              <button mat-flat-button color="primary" type="submit" [disabled]="respondForm.invalid || responding">
                {{ responding ? 'Submitting...' : 'Submit Response & Resume Review' }}
              </button>
            </form>
          </div>
        }

        <div class="detail-grid">
          <div class="left-col">
            <div class="surface-card section-card">
              <h3>Incident &amp; Financial Summary</h3>
              <div class="kv-grid">
                <div><span class="kv-label">Claimant</span><strong>{{ claim.customerName }}</strong></div>
                <div><span class="kv-label">Assigned Officer</span><strong>{{ claim.assignedOfficerName || 'Pending Assignment' }}</strong></div>
                <div><span class="kv-label">Incident Date</span><strong>{{ claim.incidentDate | date: 'mediumDate' }}</strong></div>
                <div><span class="kv-label">Location</span><strong>{{ claim.incidentLocation }}</strong></div>
                @if (claim.vehicleRegistration) {
                  <div><span class="kv-label">Vehicle Reg</span><strong>{{ claim.vehicleRegistration }}</strong></div>
                }
                @if (claim.propertyAddress) {
                  <div><span class="kv-label">Property Address</span><strong>{{ claim.propertyAddress }}</strong></div>
                }
                <div>
                  <span class="kv-label">Estimated Amount</span>
                  <strong>{{ claim.estimatedAmount | number: '1.2-2' }} {{ claim.currency }}</strong>
                </div>
                @if (claim.approvedAmount) {
                  <div>
                    <span class="kv-label">Approved Amount</span>
                    <strong class="text-green">{{ claim.approvedAmount | number: '1.2-2' }} {{ claim.currency }}</strong>
                  </div>
                }
                @if (claim.settledAmount) {
                  <div>
                    <span class="kv-label">Settled Amount</span>
                    <strong class="text-green">{{ claim.settledAmount | number: '1.2-2' }} {{ claim.currency }}</strong>
                  </div>
                }
              </div>
              <div class="desc-box">
                <span class="kv-label">Incident Description</span>
                <p>{{ claim.description }}</p>
              </div>
            </div>

            @if (claim.decisions.length > 0 || claim.settlement) {
              <div class="surface-card section-card">
                <h3>Decisions &amp; Settlement</h3>
                @for (d of claim.decisions; track d.id) {
                  <div class="decision-row">
                    <div>
                      <strong>{{ d.decisionType.replace('_', ' ') }}</strong>
                      @if (d.approvedAmount) {
                        <span> &mdash; {{ d.approvedAmount | number: '1.2-2' }} {{ claim.currency }}</span>
                      }
                      <div class="sub-meta">By {{ d.officerName }} on {{ d.decidedAt | date: 'medium' }}</div>
                    </div>
                    <p>{{ d.remarks }}</p>
                  </div>
                }
                @if (claim.settlement) {
                  <div class="settlement-box">
                    <strong>Settlement Disbursed: {{ claim.settlement.settlementAmount | number: '1.2-2' }} {{ claim.settlement.currency }}</strong>
                    <div>Method: {{ claim.settlement.paymentMethod }} &bull; Reference: <code>{{ claim.settlement.paymentReference }}</code></div>
                    <div class="sub-meta">Processed by {{ claim.settlement.settledByName }} on {{ claim.settlement.settledAt | date: 'medium' }}</div>
                  </div>
                }
              </div>
            }

            <div class="surface-card section-card">
              <h3>Supporting Documents</h3>
              <app-document-upload
                [claimId]="claim.id"
                [documents]="claim.documents"
                [allowUpload]="claim.status !== 'SETTLED' && claim.status !== 'REJECTED'"
                (documentUploaded)="loadClaim()"
              ></app-document-upload>
            </div>
          </div>

          <div class="right-col">
            <div class="surface-card section-card">
              <h3>Claim Audit Timeline</h3>
              <app-claim-timeline [history]="claim.history"></app-claim-timeline>
            </div>
          </div>
        </div>
      }
    </div>
  `,
  styles: [`
    .header-top { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
    .detail-grid { display: grid; grid-template-columns: 1.25fr 0.95fr; gap: 20px; align-items: start; }
    .left-col, .right-col { display: flex; flex-direction: column; gap: 20px; }
    .section-card { padding: 20px 22px; }
    .section-card h3 { margin: 0 0 16px; font-size: 1.05rem; color: #0c1f3f; }
    .kv-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 14px; }
    .kv-label { display: block; font-size: 0.75rem; text-transform: uppercase; color: #64748b; margin-bottom: 2px; }
    .desc-box { margin-top: 16px; padding-top: 14px; border-top: 1px solid #e2e8f0; }
    .desc-box p { margin: 4px 0 0; line-height: 1.55; }
    .text-green { color: #15803d; }
    .info-alert {
      padding: 18px 20px;
      margin-bottom: 20px;
      border-left: 4px solid #ea580c;
      background: #fff7ed;
    }
    .alert-title { display: flex; align-items: center; gap: 8px; font-weight: 700; color: #9a3412; }
    .alert-msg { margin: 8px 0 14px; color: #7c2d12; }
    .respond-form { display: flex; flex-direction: column; gap: 8px; align-items: flex-start; }
    .decision-row { padding: 10px 12px; background: #f8fafc; border-radius: 8px; margin-bottom: 10px; }
    .decision-row p { margin: 6px 0 0; font-size: 0.9rem; }
    .settlement-box { padding: 12px 14px; background: #ecfdf5; border: 1px solid #a7f3d0; border-radius: 8px; color: #065f46; }
    .sub-meta { font-size: 0.78rem; color: #64748b; margin-top: 2px; }
    .spinner-box { display: flex; justify-content: center; padding: 64px; }
    @media (max-width: 960px) { .detail-grid { grid-template-columns: 1fr; } }
  `],
})
export class ClaimTrackingComponent implements OnInit {
  claim?: ClaimDetail;
  loading = true;
  responding = false;
  readonly respondForm;

  constructor(
    private readonly route: ActivatedRoute,
    private readonly fb: FormBuilder,
    private readonly authService: AuthService,
    private readonly claimsService: ClaimsService,
    private readonly snackBar: MatSnackBar
  ) {
    this.respondForm = this.fb.group({
      message: ['', [Validators.required, Validators.minLength(3)]],
    });
  }

  get isCustomer(): boolean {
    return this.authService.currentUser?.role === 'CUSTOMER';
  }

  get backRoute(): string {
    return this.authService.defaultRouteForRole();
  }

  ngOnInit(): void {
    this.loadClaim();
  }

  loadClaim(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) return;
    this.loading = true;
    this.claimsService.getClaimById(id).subscribe({
      next: (data) => {
        this.claim = data;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.snackBar.open('Could not load claim details', 'Close', { duration: 3000 });
      },
    });
  }

  submitInfoResponse(): void {
    if (!this.claim || this.respondForm.invalid || this.responding) return;
    this.responding = true;
    this.claimsService.respondToInfoRequest(this.claim.id, this.respondForm.value.message!).subscribe({
      next: (updated) => {
        this.claim = updated;
        this.responding = false;
        this.respondForm.reset();
        this.snackBar.open('Response submitted. Claim is back under review.', 'Close', { duration: 3500 });
      },
      error: (err) => {
        this.responding = false;
        this.snackBar.open(err?.error?.message || 'Failed to submit response', 'Close', { duration: 3500 });
      },
    });
  }
}
