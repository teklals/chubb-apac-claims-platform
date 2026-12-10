import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatTabsModule } from '@angular/material/tabs';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { APAC_MARKETS } from '../../../core/models/claims.models';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatTabsModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatSnackBarModule,
  ],
  template: `
    <div class="auth-shell">
      <div class="auth-hero">
        <div class="hero-badge">CHUBB APAC &bull; CLAIMS PLATFORM</div>
        <h1>Unified Motor &amp; Property Claims Portal</h1>
        <p>
          Serving claimants, claims officers, and regional managers across Singapore, Hong Kong,
          Australia, Japan, Thailand, and Malaysia.
        </p>

        <div class="demo-box">
          <div class="demo-title">Quick Demo Credentials (Password: <code>Password123!</code>)</div>
          <div class="demo-buttons">
            <button mat-stroked-button (click)="fillDemo('customer@chubb-demo.com')">
              <mat-icon>person</mat-icon> Customer (SG)
            </button>
            <button mat-stroked-button (click)="fillDemo('officer@chubb-demo.com')">
              <mat-icon>badge</mat-icon> Claims Officer (SG)
            </button>
            <button mat-stroked-button (click)="fillDemo('manager@chubb-demo.com')">
              <mat-icon>admin_panel_settings</mat-icon> Manager (APAC)
            </button>
          </div>
        </div>
      </div>

      <mat-card class="auth-card">
        <mat-tab-group [(selectedIndex)]="selectedTab">
          <mat-tab label="Sign In">
            <form [formGroup]="loginForm" (ngSubmit)="onLogin()" class="auth-form">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Email Address</mat-label>
                <input matInput type="email" formControlName="email" placeholder="you@example.com" />
              </mat-form-field>

              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Password</mat-label>
                <input matInput type="password" formControlName="password" />
              </mat-form-field>

              @if (errorMessage) {
                <div class="error-banner">{{ errorMessage }}</div>
              }

              <button
                mat-flat-button
                color="primary"
                type="submit"
                class="submit-btn"
                [disabled]="loginForm.invalid || loading"
              >
                {{ loading ? 'Signing In...' : 'Sign In' }}
              </button>
            </form>
          </mat-tab>

          <mat-tab label="Customer Registration">
            <form [formGroup]="registerForm" (ngSubmit)="onRegister()" class="auth-form">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Full Name</mat-label>
                <input matInput formControlName="fullName" />
              </mat-form-field>

              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Email Address</mat-label>
                <input matInput type="email" formControlName="email" />
              </mat-form-field>

              <div class="two-col">
                <mat-form-field appearance="outline">
                  <mat-label>APAC Market</mat-label>
                  <mat-select formControlName="marketCode">
                    @for (m of markets; track m.code) {
                      <mat-option [value]="m.code">{{ m.country }} ({{ m.currency }})</mat-option>
                    }
                  </mat-select>
                </mat-form-field>

                <mat-form-field appearance="outline">
                  <mat-label>Phone (Optional)</mat-label>
                  <input matInput formControlName="phone" />
                </mat-form-field>
              </div>

              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Password (min 8 characters)</mat-label>
                <input matInput type="password" formControlName="password" />
              </mat-form-field>

              @if (errorMessage) {
                <div class="error-banner">{{ errorMessage }}</div>
              }

              <button
                mat-flat-button
                color="primary"
                type="submit"
                class="submit-btn"
                [disabled]="registerForm.invalid || loading"
              >
                {{ loading ? 'Creating Account...' : 'Create Customer Account' }}
              </button>
            </form>
          </mat-tab>
        </mat-tab-group>
      </mat-card>
    </div>
  `,
  styles: [`
    .auth-shell {
      min-height: 100vh;
      background: linear-gradient(135deg, #0c1f3f 0%, #00468c 60%, #005eb8 100%);
      display: grid;
      grid-template-columns: 1.1fr 0.9fr;
      align-items: center;
      gap: 40px;
      padding: 32px 6%;
    }
    .auth-hero { color: #ffffff; max-width: 560px; }
    .hero-badge {
      display: inline-block;
      padding: 6px 12px;
      border-radius: 999px;
      background: rgba(255, 255, 255, 0.14);
      font-size: 0.76rem;
      font-weight: 700;
      letter-spacing: 0.08em;
      margin-bottom: 18px;
    }
    .auth-hero h1 { font-size: 2.3rem; line-height: 1.15; margin: 0 0 14px; font-weight: 700; }
    .auth-hero p { font-size: 1.02rem; color: #dbeafe; line-height: 1.6; margin: 0 0 28px; }
    .demo-box {
      background: rgba(255, 255, 255, 0.1);
      border: 1px solid rgba(255, 255, 255, 0.22);
      border-radius: 12px;
      padding: 16px;
    }
    .demo-title { font-size: 0.85rem; margin-bottom: 12px; color: #e0f2fe; }
    .demo-title code { background: rgba(0, 0, 0, 0.25); padding: 2px 6px; border-radius: 4px; }
    .demo-buttons { display: flex; flex-wrap: wrap; gap: 10px; }
    .demo-buttons button {
      color: #ffffff !important;
      border-color: rgba(255, 255, 255, 0.45) !important;
    }
    .auth-card {
      padding: 20px 24px 28px;
      border-radius: 16px !important;
      max-width: 460px;
      width: 100%;
      justify-self: center;
    }
    .auth-form {
      display: flex;
      flex-direction: column;
      gap: 12px;
      padding-top: 22px;
    }
    .two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
    .submit-btn { height: 46px; font-weight: 600; font-size: 0.96rem; margin-top: 6px; }
    .error-banner {
      background: #fee2e2;
      color: #b91c1c;
      padding: 10px 12px;
      border-radius: 8px;
      font-size: 0.86rem;
    }
    @media (max-width: 960px) {
      .auth-shell { grid-template-columns: 1fr; padding: 24px 16px; }
      .auth-hero { max-width: 100%; }
    }
  `],
})
export class LoginComponent implements OnInit {
  markets = APAC_MARKETS;
  selectedTab = 0;
  loading = false;
  errorMessage = '';

  readonly loginForm;
  readonly registerForm;

  constructor(
    private readonly fb: FormBuilder,
    private readonly authService: AuthService,
    private readonly router: Router,
    private readonly snackBar: MatSnackBar
  ) {
    this.loginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required]],
    });

    this.registerForm = this.fb.group({
      fullName: ['', [Validators.required, Validators.minLength(2)]],
      email: ['', [Validators.required, Validators.email]],
      marketCode: ['SG', [Validators.required]],
      phone: [''],
      password: ['', [Validators.required, Validators.minLength(8)]],
    });
  }

  ngOnInit(): void {
    if (this.authService.isAuthenticated) {
      this.router.navigate([this.authService.defaultRouteForRole()]);
    }
  }

  fillDemo(email: string): void {
    this.selectedTab = 0;
    this.errorMessage = '';
    this.loginForm.patchValue({ email, password: 'Password123!' });
  }

  onLogin(): void {
    if (this.loginForm.invalid || this.loading) return;
    this.loading = true;
    this.errorMessage = '';
    const { email, password } = this.loginForm.getRawValue();

    this.authService.login(email!, password!).subscribe({
      next: (auth) => {
        this.loading = false;
        this.snackBar.open(`Welcome back, ${auth.user.fullName}`, 'Close', { duration: 2500 });
        this.router.navigate([this.authService.defaultRouteForRole(auth.user.role)]);
      },
      error: (err) => {
        this.loading = false;
        this.errorMessage = err?.error?.message || 'Invalid email or password';
      },
    });
  }

  onRegister(): void {
    if (this.registerForm.invalid || this.loading) return;
    this.loading = true;
    this.errorMessage = '';
    const val = this.registerForm.getRawValue();

    this.authService
      .register({
        fullName: val.fullName!,
        email: val.email!,
        password: val.password!,
        marketCode: val.marketCode!,
        phone: val.phone || undefined,
      })
      .subscribe({
        next: (auth) => {
          this.loading = false;
          this.snackBar.open('Account created successfully', 'Close', { duration: 2500 });
          this.router.navigate([this.authService.defaultRouteForRole(auth.user.role)]);
        },
        error: (err) => {
          this.loading = false;
          this.errorMessage = err?.error?.message || 'Registration failed';
        },
      });
  }
}
