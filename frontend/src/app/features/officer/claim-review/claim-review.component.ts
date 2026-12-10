import { Component, OnInit } from '@angular/core';
import { CommonModule, DatePipe, DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatDividerModule } from '@angular/material/divider';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ClaimDetail, UserSummary } from '../../../core/models/claims.models';
import { AuthService } from '../../../core/services/auth.service';
import { ClaimsService } from '../../../core/services/claims.service';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { ClaimTimelineComponent } from '../../../shared/components/claim-timeline/claim-timeline.component';
import { DocumentUploadComponent } from '../../../shared/components/document-upload/document-upload.component';

@Component({
  selector: 'app-claim-review',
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
    MatSelectModule,
    MatDividerModule,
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
              Policy {{ claim.policyNumber }} &bull; {{ claim.claimType }} &bull; {{ claim.marketCode }} ({{ claim.currency }})
            </p>
          </div>
          <a mat-stroked-button routerLink="/officer/dashboard">
            <mat-icon>arrow_back</mat-icon> Back to Workbench
          </a>
        </div>

        <div class="review-grid">
          <div class="left-col">
            <div class="surface-card section-card">
              <h3>Claim Details</h3>
              <div class="kv-grid">
                <div><span class="kv-label">Claimant</span><strong>{{ claim.customerName }} ({{ claim.customerEmail }})</strong></div>
                <div><span class="kv-label">Assigned Officer</span><strong>{{ claim.assignedOfficerName || 'Unassigned' }}</strong></div>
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
                    <span class="kv-label">Approved Payout</span>
                    <strong class="text-green">{{ claim.approvedAmount | number: '1.2-2' }} {{ claim.currency }}</strong>
                  </div>
                }
              </div>
              <div class="desc-box">
                <span class="kv-label">Incident Description</span>
                <p>{{ claim.description }}</p>
              </div>
            </div>

            <div class="surface-card section-card">
              <h3>Assessment &amp; Workflow Actions</h3>

              @if (claim.status === 'SUBMITTED') {
                <div class="action-block">
                  <p>This claim is in the unassigned incoming queue.</p>
                  <button mat-flat-button color="primary" (click)="assignToMe()" [disabled]="busy">
                    <mat-icon>person_add</mat-icon> Pick Up &amp; Assign to Me
                  </button>
                </div>
              }

              @if (claim.status === 'ASSIGNED') {
                <div class="action-block">
                  @if (isAssignedToMe) {
                    <p>Claim is assigned to you. Begin formal review to assess documents and coverage.</p>
                    <button mat-flat-button color="primary" (click)="startReview()" [disabled]="busy">
                      <mat-icon>play_arrow</mat-icon> Start Formal Review
                    </button>
                  } @else {
                    <p>Currently assigned to <strong>{{ claim.assignedOfficerName }}</strong>.</p>
                    <button mat-stroked-button color="primary" (click)="assignToMe()" [disabled]="busy">
                      Reassign to Me
                    </button>
                  }
                </div>
              }

              @if (claim.status === 'UNDER_REVIEW' && isAssignedToMe) {
                <div class="forms-stack">
                  <form [formGroup]="decisionForm" class="action-panel">
                    <h4>Approve or Reject Claim</h4>
                    <div class="grid-two">
                      <mat-form-field appearance="outline">
                        <mat-label>Decision</mat-label>
                        <mat-select formControlName="decision">
                          <mat-option value="APPROVED">Approve Claim</mat-option>
                          <mat-option value="REJECTED">Reject Claim</mat-option>
                        </mat-select>
                      </mat-form-field>

                      @if (decisionForm.value.decision === 'APPROVED') {
                        <mat-form-field appearance="outline">
                          <mat-label>Approved Amount ({{ claim.currency }})</mat-label>
                          <input matInput type="number" step="0.01" formControlName="approvedAmount" />
                        </mat-form-field>
                      }
                    </div>
                    <mat-form-field appearance="outline" class="full-width">
                      <mat-label>Assessment Remarks</mat-label>
                      <textarea matInput rows="2" formControlName="remarks"></textarea>
                    </mat-form-field>
                    <button
                      mat-flat-button
                      [color]="decisionForm.value.decision === 'REJECTED' ? 'warn' : 'primary'"
                      (click)="submitDecision()"
                      [disabled]="decisionForm.invalid || busy"
                    >
                      {{ decisionForm.value.decision === 'REJECTED' ? 'Confirm Rejection' : 'Confirm Approval' }}
                    </button>
                  </form>

                  <mat-divider></mat-divider>

                  <form [formGroup]="infoForm" (ngSubmit)="requestInfo()" class="action-panel">
                    <h4>Request Additional Information</h4>
                    <mat-form-field appearance="outline" class="full-width">
                      <mat-label>Message to Claimant</mat-label>
                      <textarea matInput rows="2" formControlName="message" placeholder="Specify missing invoices, photos, or reports..."></textarea>
                    </mat-form-field>
                    <button mat-stroked-button color="accent" type="submit" [disabled]="infoForm.invalid || busy">
                      <mat-icon>help_outline</mat-icon> Request Information
                    </button>
                  </form>
                </div>
              }

              @if (claim.status === 'MORE_INFO_REQUIRED') {
                <div class="waiting-banner">
                  Waiting for claimant response: <em>"{{ claim.infoRequestMessage }}"</em>
                </div>
              }

              @if (claim.status === 'APPROVED') {
                <form [formGroup]="settlementForm" (ngSubmit)="processSettlement()" class="action-panel">
                  <h4>Process Financial Settlement</h4>
                  <div class="grid-two">
                    <mat-form-field appearance="outline">
                      <mat-label>Settlement Amount ({{ claim.currency }})</mat-label>
                      <input matInput type="number" step="0.01" formControlName="settlementAmount" />
                    </mat-form-field>

                    <mat-form-field appearance="outline">
                      <mat-label>Payment Method</mat-label>
                      <mat-select formControlName="paymentMethod">
                        <mat-option value="BANK_TRANSFER">Bank Transfer</mat-option>
                        <mat-option value="FAST">FAST / Instant Transfer</mat-option>
                        <mat-option value="GIRO">GIRO</mat-option>
                        <mat-option value="CHEQUE">Cheque</mat-option>
                      </mat-select>
                    </mat-form-field>
                  </div>

                  <div class="grid-two">
                    <mat-form-field appearance="outline">
                      <mat-label>Payment Reference (Optional)</mat-label>
                      <input matInput formControlName="paymentReference" placeholder="Auto-generated if blank" />
                    </mat-form-field>

                    <mat-form-field appearance="outline">
                      <mat-label>Settlement Notes</mat-label>
                      <input matInput formControlName="notes" />
                    </mat-form-field>
                  </div>

                  <button mat-flat-button color="primary" type="submit" [disabled]="settlementForm.invalid || busy">
                    <mat-icon>payments</mat-icon> Disburse &amp; Mark Settled
                  </button>
                </form>
              }

              @if (claim.status === 'SETTLED' || claim.status === 'REJECTED') {
                <div class="closed-banner">
                  This claim is closed (<strong>{{ claim.status }}</strong>) on {{ claim.closedAt | date: 'medium' }}.
                  @if (claim.settlement) {
                    <div>
                      Paid {{ claim.settlement.settlementAmount | number: '1.2-2' }} {{ claim.settlement.currency }}
                      via {{ claim.settlement.paymentMethod }} (Ref: <code>{{ claim.settlement.paymentReference }}</code>)
                    </div>
                  }
                </div>
              }

              @if (claim.status === 'ASSIGNED' || claim.status === 'SUBMITTED') {
                <div class="reassign-row">
                  <mat-form-field appearance="outline" class="officer-select">
                    <mat-label>Assign / Delegate to Officer</mat-label>
                    <mat-select #officerSelect>
                      @for (off of officers; track off.id) {
                        <mat-option [value]="off.id">{{ off.fullName }} ({{ off.marketCode }})</mat-option>
                      }
                    </mat-select>
                  </mat-form-field>
                  <button
                    mat-stroked-button
                    (click)="assignToOfficer(officerSelect.value)"
                    [disabled]="!officerSelect.value || busy"
                  >
                    Assign
                  </button>
                </div>
              }
            </div>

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
              <h3>Complete Audit History</h3>
              <app-claim-timeline [history]="claim.history"></app-claim-timeline>
            </div>
          </div>
        </div>
      }
    </div>
  `,
  styles: [`
    .header-top { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
    .review-grid { display: grid; grid-template-columns: 1.25fr 0.95fr; gap: 20px; align-items: start; }
    .left-col, .right-col { display: flex; flex-direction: column; gap: 20px; }
    .section-card { padding: 20px 22px; }
    .section-card h3 { margin: 0 0 16px; font-size: 1.05rem; color: #0c1f3f; }
    .kv-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 14px; }
    .kv-label { display: block; font-size: 0.75rem; text-transform: uppercase; color: #64748b; margin-bottom: 2px; }
    .desc-box { margin-top: 14px; padding-top: 12px; border-top: 1px solid #e2e8f0; }
    .desc-box p { margin: 4px 0 0; line-height: 1.5; }
    .text-green { color: #15803d; }
    .forms-stack { display: flex; flex-direction: column; gap: 20px; }
    .action-panel { display: flex; flex-direction: column; gap: 10px; align-items: flex-start; }
    .action-panel h4 { margin: 0 0 4px; color: #0c1f3f; }
    .grid-two { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; width: 100%; }
    .waiting-banner { background: #fff7ed; padding: 14px; border-radius: 8px; color: #9a3412; }
    .closed-banner { background: #f1f5f9; padding: 14px; border-radius: 8px; color: #334155; }
    .reassign-row { display: flex; gap: 12px; align-items: center; margin-top: 18px; padding-top: 14px; border-top: 1px solid #e2e8f0; }
    .officer-select { flex: 1; margin-bottom: -1.25em; }
    .spinner-box { display: flex; justify-content: center; padding: 64px; }
    @media (max-width: 960px) { .review-grid, .grid-two { grid-template-columns: 1fr; } }
  `],
})
export class ClaimReviewComponent implements OnInit {
  claim?: ClaimDetail;
  officers: UserSummary[] = [];
  loading = true;
  busy = false;

  readonly decisionForm;
  readonly infoForm;
  readonly settlementForm;

  constructor(
    private readonly route: ActivatedRoute,
    private readonly fb: FormBuilder,
    private readonly authService: AuthService,
    private readonly claimsService: ClaimsService,
    private readonly snackBar: MatSnackBar
  ) {
    this.decisionForm = this.fb.group({
      decision: ['APPROVED' as 'APPROVED' | 'REJECTED', [Validators.required]],
      approvedAmount: [null as number | null],
      remarks: ['', [Validators.required, Validators.minLength(5)]],
    });
    this.infoForm = this.fb.group({
      message: ['', [Validators.required, Validators.minLength(5)]],
    });
    this.settlementForm = this.fb.group({
      settlementAmount: [null as number | null, [Validators.required, Validators.min(0.01)]],
      paymentMethod: ['BANK_TRANSFER', [Validators.required]],
      paymentReference: [''],
      notes: [''],
    });
  }

  get isAssignedToMe(): boolean {
    return !!this.claim && this.claim.assignedOfficerId === this.authService.currentUser?.id;
  }

  ngOnInit(): void {
    this.claimsService.listOfficers().subscribe({ next: (list) => (this.officers = list) });
    this.loadClaim();
  }

  loadClaim(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) return;
    this.loading = true;
    this.claimsService.getClaimById(id).subscribe({
      next: (data) => {
        this.claim = data;
        this.decisionForm.patchValue({ approvedAmount: data.estimatedAmount });
        if (data.approvedAmount) {
          this.settlementForm.patchValue({ settlementAmount: data.approvedAmount });
        }
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.snackBar.open('Could not load claim', 'Close', { duration: 3000 });
      },
    });
  }

  assignToMe(): void {
    if (!this.claim) return;
    this.busy = true;
    this.claimsService.assignClaim(this.claim.id).subscribe({
      next: (updated) => {
        this.claim = updated;
        this.busy = false;
        this.snackBar.open('Claim assigned to you', 'Close', { duration: 2500 });
      },
      error: (err) => this.handleErr(err),
    });
  }

  assignToOfficer(officerId: string): void {
    if (!this.claim || !officerId) return;
    this.busy = true;
    this.claimsService.assignClaim(this.claim.id, officerId).subscribe({
      next: (updated) => {
        this.claim = updated;
        this.busy = false;
        this.snackBar.open('Claim assigned', 'Close', { duration: 2500 });
      },
      error: (err) => this.handleErr(err),
    });
  }

  startReview(): void {
    if (!this.claim) return;
    this.busy = true;
    this.claimsService.startReview(this.claim.id).subscribe({
      next: (updated) => {
        this.claim = updated;
        this.busy = false;
        this.snackBar.open('Claim moved to UNDER REVIEW', 'Close', { duration: 2500 });
      },
      error: (err) => this.handleErr(err),
    });
  }

  requestInfo(): void {
    if (!this.claim || this.infoForm.invalid) return;
    this.busy = true;
    this.claimsService.requestInformation(this.claim.id, this.infoForm.value.message!).subscribe({
      next: (updated) => {
        this.claim = updated;
        this.busy = false;
        this.infoForm.reset();
        this.snackBar.open('Information request sent to claimant', 'Close', { duration: 3000 });
      },
      error: (err) => this.handleErr(err),
    });
  }

  submitDecision(): void {
    if (!this.claim || this.decisionForm.invalid) return;
    const v = this.decisionForm.getRawValue();
    if (v.decision === 'APPROVED' && (!v.approvedAmount || v.approvedAmount <= 0)) {
      this.snackBar.open('Approved amount must be greater than zero', 'Close', { duration: 3000 });
      return;
    }
    this.busy = true;
    this.claimsService
      .makeDecision(this.claim.id, {
        decision: v.decision!,
        approvedAmount: v.decision === 'APPROVED' ? Number(v.approvedAmount) : undefined,
        remarks: v.remarks!,
      })
      .subscribe({
        next: (updated) => {
          this.claim = updated;
          this.busy = false;
          if (updated.approvedAmount) {
            this.settlementForm.patchValue({ settlementAmount: updated.approvedAmount });
          }
          this.snackBar.open(`Claim ${updated.status}`, 'Close', { duration: 3000 });
        },
        error: (err) => this.handleErr(err),
      });
  }

  processSettlement(): void {
    if (!this.claim || this.settlementForm.invalid) return;
    const v = this.settlementForm.getRawValue();
    this.busy = true;
    this.claimsService
      .processSettlement(this.claim.id, {
        settlementAmount: Number(v.settlementAmount),
        paymentMethod: v.paymentMethod!,
        paymentReference: v.paymentReference || undefined,
        notes: v.notes || undefined,
      })
      .subscribe({
        next: (updated) => {
          this.claim = updated;
          this.busy = false;
          this.snackBar.open('Settlement processed and claim closed', 'Close', { duration: 3500 });
        },
        error: (err) => this.handleErr(err),
      });
  }

  private handleErr(err: any): void {
    this.busy = false;
    this.snackBar.open(err?.error?.message || 'Action failed', 'Close', { duration: 4000 });
  }
}
