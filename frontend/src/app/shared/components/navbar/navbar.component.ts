import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatBadgeModule } from '@angular/material/badge';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';
import { Subscription, interval, startWith, switchMap } from 'rxjs';
import { NotificationItem, UserSummary } from '../../../core/models/claims.models';
import { AuthService } from '../../../core/services/auth.service';
import { NotificationService } from '../../../core/services/notification.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatBadgeModule,
    MatMenuModule,
    MatDividerModule,
  ],
  template: `
    @if (user) {
      <mat-toolbar class="app-toolbar">
        <div class="toolbar-inner">
          <a class="brand" [routerLink]="homeLink">
            <span class="brand-mark">CHUBB</span>
            <span class="brand-sub">APAC Claims</span>
          </a>

          <nav class="nav-links">
            @if (user.role === 'CUSTOMER') {
              <a mat-button routerLink="/customer/dashboard" routerLinkActive="active-link">
                <mat-icon>dashboard</mat-icon>
                My Dashboard
              </a>
              <a mat-button routerLink="/customer/submit-claim" routerLinkActive="active-link">
                <mat-icon>add_circle_outline</mat-icon>
                Submit Claim
              </a>
            }

            @if (user.role === 'CLAIMS_OFFICER') {
              <a mat-button routerLink="/officer/dashboard" routerLinkActive="active-link">
                <mat-icon>assignment</mat-icon>
                Officer Workbench
              </a>
            }

            @if (user.role === 'MANAGER') {
              <a mat-button routerLink="/manager/dashboard" routerLinkActive="active-link">
                <mat-icon>insights</mat-icon>
                Executive Dashboard
              </a>
            }
          </nav>

          <div class="toolbar-actions">
            <button
              mat-icon-button
              [matMenuTriggerFor]="notifMenu"
              (click)="loadNotifications()"
              aria-label="Notifications"
            >
              <mat-icon
                [matBadge]="unreadCount > 0 ? unreadCount : null"
                matBadgeColor="warn"
                matBadgeSize="small"
                aria-hidden="false"
              >
                notifications
              </mat-icon>
            </button>

            <mat-menu #notifMenu="matMenu" class="notif-menu">
              <div class="notif-header" (click)="$event.stopPropagation()">
                <strong>Notifications</strong>
                <span class="notif-sub">Async Kafka Feed</span>
              </div>
              <mat-divider></mat-divider>
              @for (n of notifications; track n.id) {
                <button mat-menu-item (click)="openNotification(n)" [class.unread-notif]="!n.read">
                  <div class="notif-item">
                    <div class="notif-title">{{ n.title }}</div>
                    <div class="notif-msg">{{ n.message }}</div>
                    <div class="notif-time">{{ n.createdAt | date: 'short' }}</div>
                  </div>
                </button>
              } @empty {
                <div class="notif-empty">No notifications yet.</div>
              }
            </mat-menu>

            <div class="user-chip">
              <div class="user-name">{{ user.fullName }}</div>
              <div class="user-meta">{{ user.role.replace('_', ' ') }} &bull; {{ user.marketCode }}</div>
            </div>

            <button mat-stroked-button class="logout-btn" (click)="logout()">
              <mat-icon>logout</mat-icon>
              Sign Out
            </button>
          </div>
        </div>
      </mat-toolbar>
    }
  `,
  styles: [`
    .app-toolbar {
      background: #0c1f3f;
      color: #ffffff;
      position: sticky;
      top: 0;
      z-index: 100;
      height: 64px;
      padding: 0 16px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.16);
    }
    .toolbar-inner {
      max-width: 1280px;
      width: 100%;
      margin: 0 auto;
      display: flex;
      align-items: center;
      gap: 20px;
    }
    .brand {
      display: flex;
      align-items: baseline;
      gap: 8px;
      text-decoration: none;
      color: #ffffff;
    }
    .brand-mark {
      font-weight: 800;
      letter-spacing: 0.14em;
      font-size: 1.1rem;
    }
    .brand-sub {
      font-size: 0.82rem;
      color: #7dd3fc;
      font-weight: 500;
    }
    .nav-links {
      display: flex;
      gap: 6px;
    }
    .nav-links a {
      color: #cbd5e1;
      font-weight: 500;
    }
    .nav-links a.active-link {
      color: #ffffff;
      background: rgba(255, 255, 255, 0.12);
    }
    .toolbar-actions {
      margin-left: auto;
      display: flex;
      align-items: center;
      gap: 14px;
    }
    .user-chip {
      text-align: right;
      line-height: 1.2;
    }
    .user-name {
      font-size: 0.86rem;
      font-weight: 600;
    }
    .user-meta {
      font-size: 0.72rem;
      color: #93c5fd;
    }
    .logout-btn {
      color: #ffffff !important;
      border-color: rgba(255, 255, 255, 0.35) !important;
    }
    .notif-header {
      padding: 10px 16px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      min-width: 290px;
    }
    .notif-sub { font-size: 0.72rem; color: #64748b; }
    .notif-item {
      white-space: normal;
      line-height: 1.3;
      padding: 6px 0;
      max-width: 310px;
    }
    .notif-title { font-weight: 600; font-size: 0.85rem; }
    .notif-msg { font-size: 0.78rem; color: #475569; margin-top: 2px; }
    .notif-time { font-size: 0.7rem; color: #94a3b8; margin-top: 2px; }
    .unread-notif { background: #eff6ff; }
    .notif-empty { padding: 16px; text-align: center; color: #64748b; font-size: 0.85rem; }
    @media (max-width: 768px) {
      .user-chip { display: none; }
      .brand-sub { display: none; }
    }
  `],
})
export class NavbarComponent implements OnInit, OnDestroy {
  user: UserSummary | null = null;
  unreadCount = 0;
  notifications: NotificationItem[] = [];
  private sub = new Subscription();

  constructor(
    private readonly authService: AuthService,
    private readonly notificationService: NotificationService,
    private readonly router: Router
  ) {}

  get homeLink(): string {
    return this.authService.defaultRouteForRole();
  }

  ngOnInit(): void {
    this.sub.add(
      this.authService.currentUser$.subscribe((u) => {
        this.user = u;
        if (u) {
          this.refreshUnread();
        } else {
          this.unreadCount = 0;
          this.notifications = [];
        }
      })
    );

    this.sub.add(
      interval(15000)
        .pipe(
          startWith(0),
          switchMap(() => (this.authService.isAuthenticated ? this.notificationService.getUnreadCount() : []))
        )
        .subscribe({
          next: (count) => {
            if (typeof count === 'number') this.unreadCount = count;
          },
          error: () => {},
        })
    );
  }

  ngOnDestroy(): void {
    this.sub.unsubscribe();
  }

  refreshUnread(): void {
    if (!this.authService.isAuthenticated) return;
    this.notificationService.getUnreadCount().subscribe({
      next: (c) => (this.unreadCount = c),
      error: () => {},
    });
  }

  loadNotifications(): void {
    this.notificationService.getNotifications(0, 8).subscribe({
      next: (page) => (this.notifications = page.content),
      error: () => {},
    });
  }

  openNotification(item: NotificationItem): void {
    if (!item.read) {
      this.notificationService.markAsRead(item.id).subscribe({
        next: () => {
          item.read = true;
          this.unreadCount = Math.max(0, this.unreadCount - 1);
        },
      });
    }
    if (item.claimId) {
      if (this.user?.role === 'CLAIMS_OFFICER') {
        this.router.navigate(['/officer/review', item.claimId]);
      } else {
        this.router.navigate(['/claims', item.claimId]);
      }
    }
  }

  logout(): void {
    this.authService.logout(true);
  }
}
