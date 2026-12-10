import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ClaimDocument } from '../../../core/models/claims.models';
import { ClaimsService } from '../../../core/services/claims.service';

@Component({
  selector: 'app-document-upload',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    MatSnackBarModule,
  ],
  template: `
    <div class="doc-panel">
      @if (allowUpload) {
        <form [formGroup]="uploadForm" (ngSubmit)="onUpload()" class="upload-form">
          <div class="file-picker">
            <input
              #fileInput
              type="file"
              accept=".pdf,.png,.jpg,.jpeg,.txt,.doc,.docx"
              (change)="onFileSelected($event)"
              hidden
            />
            <button type="button" mat-stroked-button color="primary" (click)="fileInput.click()">
              <mat-icon>attach_file</mat-icon>
              {{ selectedFile ? selectedFile.name : 'Choose Supporting File (PDF, JPG, PNG, DOC)' }}
            </button>
          </div>

          <mat-form-field appearance="outline" class="desc-field">
            <mat-label>Document Description</mat-label>
            <input matInput formControlName="description" placeholder="e.g. Repair invoice, police report, photos" />
          </mat-form-field>

          <button
            type="submit"
            mat-flat-button
            color="primary"
            [disabled]="!selectedFile || uploading"
          >
            <mat-icon>cloud_upload</mat-icon>
            {{ uploading ? 'Uploading...' : 'Upload Document' }}
          </button>
        </form>
        @if (uploading) {
          <mat-progress-bar mode="indeterminate" class="upload-progress"></mat-progress-bar>
        }
      }

      <div class="doc-list">
        @for (doc of documents; track doc.id) {
          <div class="doc-row">
            <mat-icon class="doc-icon">description</mat-icon>
            <div class="doc-info">
              <div class="doc-name">{{ doc.fileName }}</div>
              <div class="doc-meta">
                {{ formatSize(doc.fileSize) }} &bull; Uploaded by {{ doc.uploadedByName }} &bull;
                {{ doc.uploadedAt | date: 'short' }}
                @if (doc.description) {
                  <span> &bull; {{ doc.description }}</span>
                }
              </div>
            </div>
            <button mat-stroked-button color="primary" (click)="download(doc)">
              <mat-icon>download</mat-icon>
              Download
            </button>
          </div>
        } @empty {
          <div class="empty-docs">No supporting documents attached yet.</div>
        }
      </div>
    </div>
  `,
  styles: [`
    .doc-panel { display: flex; flex-direction: column; gap: 16px; }
    .upload-form {
      display: flex;
      flex-wrap: wrap;
      gap: 12px;
      align-items: center;
      padding: 14px;
      background: #f8fafc;
      border: 1px dashed #cbd5e1;
      border-radius: 10px;
    }
    .desc-field { flex: 1; min-width: 220px; margin-bottom: -1.25em; }
    .doc-list { display: flex; flex-direction: column; gap: 10px; }
    .doc-row {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 12px 14px;
      border: 1px solid #e2e8f0;
      border-radius: 8px;
      background: #ffffff;
    }
    .doc-icon { color: #005eb8; }
    .doc-info { flex: 1; min-width: 0; }
    .doc-name { font-weight: 600; font-size: 0.92rem; word-break: break-word; }
    .doc-meta { font-size: 0.78rem; color: #64748b; margin-top: 2px; }
    .empty-docs { color: #64748b; font-size: 0.88rem; padding: 12px 0; }
    .upload-progress { margin-top: -8px; }
  `],
})
export class DocumentUploadComponent {
  @Input({ required: true }) claimId!: string;
  @Input() documents: ClaimDocument[] = [];
  @Input() allowUpload = true;
  @Output() documentUploaded = new EventEmitter<ClaimDocument>();

  selectedFile: File | null = null;
  uploading = false;
  readonly uploadForm;

  constructor(
    private readonly fb: FormBuilder,
    private readonly claimsService: ClaimsService,
    private readonly snackBar: MatSnackBar
  ) {
    this.uploadForm = this.fb.group({
      description: ['', [Validators.maxLength(500)]],
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.selectedFile = input.files[0];
    }
  }

  onUpload(): void {
    if (!this.selectedFile || this.uploading) return;
    this.uploading = true;
    const desc = this.uploadForm.value.description ?? undefined;

    this.claimsService.uploadDocument(this.claimId, this.selectedFile, desc).subscribe({
      next: (doc) => {
        this.uploading = false;
        this.selectedFile = null;
        this.uploadForm.reset();
        this.snackBar.open(`Uploaded ${doc.fileName}`, 'Close', { duration: 3000 });
        this.documentUploaded.emit(doc);
      },
      error: (err) => {
        this.uploading = false;
        const msg = err?.error?.message || 'Document upload failed';
        this.snackBar.open(msg, 'Close', { duration: 4000 });
      },
    });
  }

  download(doc: ClaimDocument): void {
    this.claimsService.downloadDocument(this.claimId, doc.id).subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = doc.fileName;
        link.click();
        window.URL.revokeObjectURL(url);
      },
      error: () => {
        this.snackBar.open('Could not download document', 'Close', { duration: 3000 });
      },
    });
  }

  formatSize(bytes: number): string {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }
}
