import { Component, Input } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { ClaimHistory } from '../../../core/models/claims.models';
import { StatusBadgeComponent } from '../status-badge/status-badge.component';

@Component({
  selector: 'app-claim-timeline',
  standalone: true,
  imports: [CommonModule, DatePipe, MatIconModule, StatusBadgeComponent],
  template: `
    <div class="timeline">
      @for (item of history; track item.id) {
        <div class="timeline-item">
          <div class="timeline-dot">
            <mat-icon>check_circle</mat-icon>
          </div>
          <div class="timeline-content">
            <div class="timeline-top">
              <strong>{{ formatAction(item.action) }}</strong>
              <app-status-badge [status]="item.newStatus"></app-status-badge>
              <span class="timeline-time">{{ item.changedAt | date: 'medium' }}</span>
            </div>
            <div class="timeline-actor">
              By {{ item.changedByName }} ({{ item.changedByRole.replace('_', ' ') }})
            </div>
            @if (item.remarks) {
              <div class="timeline-remarks">{{ item.remarks }}</div>
            }
          </div>
        </div>
      } @empty {
        <div class="empty-state">No audit history recorded yet.</div>
      }
    </div>
  `,
  styles: [`
    .timeline {
      display: flex;
      flex-direction: column;
      gap: 16px;
      position: relative;
      padding-left: 8px;
    }
    .timeline-item {
      display: flex;
      gap: 14px;
      align-items: flex-start;
    }
    .timeline-dot mat-icon {
      color: #005eb8;
      font-size: 20px;
      width: 20px;
      height: 20px;
      margin-top: 2px;
    }
    .timeline-content {
      flex: 1;
      background: #f8fafc;
      border: 1px solid #e2e8f0;
      border-radius: 10px;
      padding: 12px 14px;
    }
    .timeline-top {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;
      margin-bottom: 4px;
    }
    .timeline-time {
      margin-left: auto;
      font-size: 0.78rem;
      color: #64748b;
    }
    .timeline-actor {
      font-size: 0.82rem;
      color: #475569;
    }
    .timeline-remarks {
      margin-top: 6px;
      font-size: 0.88rem;
      color: #1e293b;
      background: #ffffff;
      padding: 8px 10px;
      border-radius: 6px;
      border-left: 3px solid #00a3e0;
    }
  `],
})
export class ClaimTimelineComponent {
  @Input({ required: true }) history: ClaimHistory[] = [];

  formatAction(action: string): string {
    return action.replace(/_/g, ' ');
  }
}
