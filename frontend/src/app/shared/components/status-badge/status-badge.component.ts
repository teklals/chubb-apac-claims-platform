import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ClaimStatus } from '../../../core/models/claims.models';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  imports: [CommonModule],
  template: `
    <span class="status-pill" [ngClass]="'status-' + status.toLowerCase()">
      {{ formatStatus(status) }}
    </span>
  `,
  styles: [`
    .status-pill {
      display: inline-flex;
      align-items: center;
      padding: 3px 10px;
      border-radius: 999px;
      font-size: 0.74rem;
      font-weight: 600;
      letter-spacing: 0.02em;
      white-space: nowrap;
    }
    .status-submitted { background: #e0f2fe; color: #0369a1; }
    .status-assigned { background: #ede9fe; color: #6d28d9; }
    .status-under_review { background: #fef3c7; color: #b45309; }
    .status-more_info_required { background: #ffedd5; color: #c2410c; }
    .status-approved { background: #dcfce7; color: #15803d; }
    .status-rejected { background: #fee2e2; color: #b91c1c; }
    .status-settled { background: #d1fae5; color: #065f46; border: 1px solid #6ee7b7; }
  `],
})
export class StatusBadgeComponent {
  @Input({ required: true }) status!: ClaimStatus;

  formatStatus(status: ClaimStatus): string {
    return status.replace(/_/g, ' ');
  }
}
