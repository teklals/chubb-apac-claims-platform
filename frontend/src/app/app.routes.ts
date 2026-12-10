import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'customer/dashboard',
    canActivate: [authGuard, roleGuard(['CUSTOMER'])],
    loadComponent: () =>
      import('./features/customer/customer-dashboard/customer-dashboard.component').then(
        (m) => m.CustomerDashboardComponent
      ),
  },
  {
    path: 'customer/submit-claim',
    canActivate: [authGuard, roleGuard(['CUSTOMER'])],
    loadComponent: () =>
      import('./features/customer/submit-claim/submit-claim.component').then(
        (m) => m.SubmitClaimComponent
      ),
  },
  {
    path: 'claims/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/claims/claim-tracking/claim-tracking.component').then(
        (m) => m.ClaimTrackingComponent
      ),
  },
  {
    path: 'officer/dashboard',
    canActivate: [authGuard, roleGuard(['CLAIMS_OFFICER'])],
    loadComponent: () =>
      import('./features/officer/officer-dashboard/officer-dashboard.component').then(
        (m) => m.OfficerDashboardComponent
      ),
  },
  {
    path: 'officer/review/:id',
    canActivate: [authGuard, roleGuard(['CLAIMS_OFFICER'])],
    loadComponent: () =>
      import('./features/officer/claim-review/claim-review.component').then(
        (m) => m.ClaimReviewComponent
      ),
  },
  {
    path: 'manager/dashboard',
    canActivate: [authGuard, roleGuard(['MANAGER'])],
    loadComponent: () =>
      import('./features/manager/manager-dashboard/manager-dashboard.component').then(
        (m) => m.ManagerDashboardComponent
      ),
  },
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: '**', redirectTo: 'login' },
];
