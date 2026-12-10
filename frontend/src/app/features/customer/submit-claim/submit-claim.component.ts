import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { switchMap, of } from 'rxjs';
import { APAC_MARKETS, ClaimType } from '../../../core/models/claims.models';
import { AuthService } from '../../../core/services/auth.service';
import { ClaimsService } from '../../../core/services/claims.service';

@Component({
  selector: 'app-submit-claim',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatIconModule,
    MatSnackBarModule,
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1 class="page-title">Submit Insurance Claim</h1>
          <p class="page-subtitle">Report a Motor or Property incident across Chubb APAC markets.</p>
        </div>
        <a mat-stroked-button routerLink="/customer/dashboard">
          <mat-icon>arrow_back</mat-icon>
          Back to Dashboard
        </a>
      </div>

      <div class="surface-card form-card">
        <form [formGroup]="claimForm" (ngSubmit)="onSubmit()" class="claim-form">
          <div class="grid-two">
            <mat-form-field appearance="outline">
              <mat-label>Claim Type</mat-label>
              <mat-select formControlName="claimType" (selectionChange)="onTypeChange($event.value)">
                <mat-option value="MOTOR">Motor Insurance Claim</mat-option>
                <mat-option value="PROPERTY">Property Insurance Claim</mat-option>
              </mat-select>
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>APAC Market</mat-label>
              <mat-select formControlName="marketCode">
                @for (m of markets; track m.code) {
                  <mat-option [value]="m.code">{{ m.country }} ({{ m.code }} - {{ m.currency }})</mat-option>
                }
              </mat-select>
            </mat-form-field>
          </div>

          <div class="grid-two">
            <mat-form-field appearance="outline">
              <mat-label>Policy Number</mat-label>
              <input matInput formControlName="policyNumber" placeholder="e.g. POL-SG-MOT-1029" />
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Incident Date</mat-label>
              <input matInput type="date" formControlName="incidentDate" [max]="todayIso" />
            </mat-form-field>
          </div>

          <div class="grid-two">
            <mat-form-field appearance="outline">
              <mat-label>Incident Location</mat-label>
              <input matInput formControlName="incidentLocation" placeholder="City, road, or premises" />
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Estimated Claim Amount ({{ selectedCurrency }})</mat-label>
              <input matInput type="number" step="0.01" formControlName="estimatedAmount" />
            </mat-form-field>
          </div>

          @if (claimForm.value.claimType === 'MOTOR') {
            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Vehicle Registration Number</mat-label>
              <input matInput formControlName="vehicleRegistration" placeholder="e.g. SBA1234X" />
            </mat-form-field>
          } @else {
            <mat-form-field appearance="outline" class="full-width">
              <mat-label>Insured Property Address</mat-label>
              <input matInput formControlName="propertyAddress" placeholder="Full street address of insured property" />
            </mat-form-field>
          }

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Incident Description</mat-label>
            <textarea
              matInput
              rows="4"
              formControlName="description"
              placeholder="Describe what happened, extent of damage, and third parties involved..."
            ></textarea>
          </mat-form-field>

          <div class="attach-box">
            <input
              #fileInput
              type="file"
              accept=".pdf,.png,.jpg,.jpeg,.txt,.doc,.docx"
              (change)="onFileSelected($event)"
              hidden
            />
            <button type="button" mat-stroked-button color="primary" (click)="fileInput.click()">
              <mat-icon>attach_file</mat-icon>
              {{ initialFile ? initialFile.name : 'Attach Initial Evidence (Optional)' }}
            </button>
            <span class="attach-hint">Police report, repair quote, or photos (PDF, JPG, PNG, DOC)</span>
          </div>

          @if (errorMessage) {
            <div class="error-banner">{{ errorMessage }}</div>
          }

          <div class="form-actions">
            <button type="submit" mat-flat-button color="primary" [disabled]="claimForm.invalid || submitting">
              <mat-icon>send</mat-icon>
              {{ submitting ? 'Submitting Claim...' : 'Submit Claim' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  `,
  styles: [`
    .form-card { padding: 28px; max-width: 860px; }
    .claim-form { display: flex; flex-direction: column; gap: 14px; }
    .grid-two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
    .attach-box {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 12px;
      padding: 14px;
      background: #f8fafc;
      border: 1px dashed #cbd5e1;
      border-radius: 10px;
    }
    .attach-hint { font-size: 0.82rem; color: #64748b; }
    .form-actions { display: flex; justify-content: flex-end; margin-top: 8px; }
    .error-banner {
      background: #fee2e2;
      color: #b91c1c;
      padding: 10px 14px;
      border-radius: 8px;
      font-size: 0.88rem;
    }
    @media (max-width: 720px) {
      .grid-two { grid-template-columns: 1fr; }
    }
  `],
})
export class SubmitClaimComponent {
  markets = APAC_MARKETS;
  todayIso = new Date().toISOString().split('T')[0];
  initialFile: File | null = null;
  submitting = false;
  errorMessage = '';
  readonly claimForm;

  constructor(
    private readonly fb: FormBuilder,
    private readonly authService: AuthService,
    private readonly claimsService: ClaimsService,
    private readonly router: Router,
    private readonly snackBar: MatSnackBar
  ) {
    const defaultMarket = this.authService.currentUser?.marketCode || 'SG';
    this.claimForm = this.fb.group({
      claimType: ['MOTOR' as ClaimType, [Validators.required]],
      marketCode: [defaultMarket, [Validators.required]],
      policyNumber: ['', [Validators.required, Validators.minLength(4)]],
      incidentDate: [this.todayIso, [Validators.required]],
      incidentLocation: ['', [Validators.required]],
      estimatedAmount: [null as number | null, [Validators.required, Validators.min(1)]],
      vehicleRegistration: ['', [Validators.required]],
      propertyAddress: [''],
      description: ['', [Validators.required, Validators.minLength(10)]],
    });
  }

  get selectedCurrency(): string {
    const code = this.claimForm.value.marketCode;
    return this.markets.find((m) => m.code === code)?.currency ?? 'SGD';
  }

  onTypeChange(type: ClaimType): void {
    const vehicleCtrl = this.claimForm.controls.vehicleRegistration;
    const propCtrl = this.claimForm.controls.propertyAddress;
    if (type === 'MOTOR') {
      vehicleCtrl.setValidators([Validators.required]);
      propCtrl.clearValidators();
    } else {
      propCtrl.setValidators([Validators.required]);
      vehicleCtrl.clearValidators();
    }
    vehicleCtrl.updateValueAndValidity();
    propCtrl.updateValueAndValidity();
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.initialFile = input.files[0];
    }
  }

  onSubmit(): void {
    if (this.claimForm.invalid || this.submitting) return;
    this.submitting = true;
    this.errorMessage = '';
    const v = this.claimForm.getRawValue();

    this.claimsService
      .createClaim({
        claimType: v.claimType!,
        marketCode: v.marketCode!,
        policyNumber: v.policyNumber!,
        incidentDate: v.incidentDate!,
        incidentLocation: v.incidentLocation!,
        estimatedAmount: Number(v.estimatedAmount),
        vehicleRegistration: v.claimType === 'MOTOR' ? v.vehicleRegistration || undefined : undefined,
        propertyAddress: v.claimType === 'PROPERTY' ? v.propertyAddress || undefined : undefined,
        description: v.description!,
      })
      .pipe(
        switchMap((created) => {
          if (this.initialFile) {
            return this.claimsService
              .uploadDocument(created.id, this.initialFile, 'Initial claim evidence')
              .pipe(switchMap(() => of(created)));
          }
          return of(created);
        })
      )
      .subscribe({
        next: (created) => {
          this.submitting = false;
          this.snackBar.open(`Claim ${created.claimNumber} submitted`, 'Close', { duration: 3500 });
          this.router.navigate(['/claims', created.id]);
        },
        error: (err) => {
          this.submitting = false;
          this.errorMessage = err?.error?.message || 'Failed to submit claim';
        },
      });
  }
}
