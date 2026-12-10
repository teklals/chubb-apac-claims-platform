import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-metric-card',
  standalone: true,
  imports: [CommonModule, MatIconModule],
  template: `
    <div class="metric-card surface-card" [style.border-top-color]="accentColor">
      <div class="metric-header">
        <span class="metric-label">{{ label }}</span>
        <span class="metric-icon-box" [style.background]="iconBg" [style.color]="accentColor">
          <mat-icon>{{ icon }}</mat-icon>
        </span>
      </div>
      <div class="metric-value">{{ value }}</div>
      @if (hint) {
        <div class="metric-hint">{{ hint }}</div>
      }
    </div>
  `,
  styles: [`
    .metric-card {
      padding: 18px 20px;
      border-top: 3px solid #005eb8;
      display: flex;
      flex-direction: column;
      gap: 8px;
    }
    .metric-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    .metric-label {
      font-size: 0.84rem;
      font-weight: 600;
      color: #64748b;
      text-transform: uppercase;
      letter-spacing: 0.03em;
    }
    .metric-icon-box {
      width: 36px;
      height: 36px;
      border-radius: 10px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
    }
    .metric-value {
      font-size: 1.85rem;
      font-weight: 700;
      color: #0c1f3f;
      line-height: 1.1;
    }
    .metric-hint {
      font-size: 0.78rem;
      color: #64748b;
    }
  `],
})
export class MetricCardComponent {
  @Input({ required: true }) label!: string;
  @Input({ required: true }) value!: string | number;
  @Input() icon = 'analytics';
  @Input() accentColor = '#005eb8';
  @Input() iconBg = '#e0f2fe';
  @Input() hint?: string;
}
