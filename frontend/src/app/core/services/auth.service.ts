import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, map, tap } from 'rxjs';
import { ApiResponse, AuthResponse, Role, UserSummary } from '../models/claims.models';

const TOKEN_KEY = 'chubb_apac_jwt';
const USER_KEY = 'chubb_apac_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly userSubject = new BehaviorSubject<UserSummary | null>(this.loadStoredUser());
  readonly currentUser$ = this.userSubject.asObservable();

  constructor(private readonly http: HttpClient, private readonly router: Router) {}

  get currentUser(): UserSummary | null {
    return this.userSubject.value;
  }

  get token(): string | null {
    return localStorage.getItem(TOKEN_KEY);
  }

  get isAuthenticated(): boolean {
    return !!this.token && !!this.currentUser;
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<ApiResponse<AuthResponse>>('/api/auth/login', { email, password })
      .pipe(
        map((res) => res.data),
        tap((auth) => this.persistSession(auth))
      );
  }

  register(payload: {
    fullName: string;
    email: string;
    password: string;
    marketCode: string;
    phone?: string;
  }): Observable<AuthResponse> {
    return this.http
      .post<ApiResponse<AuthResponse>>('/api/auth/register', payload)
      .pipe(
        map((res) => res.data),
        tap((auth) => this.persistSession(auth))
      );
  }

  logout(redirect = true): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this.userSubject.next(null);
    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  hasRole(roles: Role[]): boolean {
    const role = this.currentUser?.role;
    return !!role && roles.includes(role);
  }

  defaultRouteForRole(role?: Role): string {
    switch (role ?? this.currentUser?.role) {
      case 'CUSTOMER':
        return '/customer/dashboard';
      case 'CLAIMS_OFFICER':
        return '/officer/dashboard';
      case 'MANAGER':
        return '/manager/dashboard';
      default:
        return '/login';
    }
  }

  private persistSession(auth: AuthResponse): void {
    localStorage.setItem(TOKEN_KEY, auth.token);
    localStorage.setItem(USER_KEY, JSON.stringify(auth.user));
    this.userSubject.next(auth.user);
  }

  private loadStoredUser(): UserSummary | null {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as UserSummary;
    } catch {
      return null;
    }
  }
}
