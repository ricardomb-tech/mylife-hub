import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatDialogModule, MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

export interface ConfirmDialogData {
  title: string;
  message: string;
  confirmText?: string;
  cancelText?: string;
}

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [CommonModule, MatDialogModule, MatButtonModule, MatIconModule],
  template: `
    <div class="confirm-dialog-container sketch-border">
      <div class="dialog-header">
        <mat-icon class="warn-icon">warning</mat-icon>
        <h3>{{ data.title }}</h3>
      </div>
      
      <div class="dialog-body">
        <p>{{ data.message }}</p>
      </div>
      
      <div class="dialog-footer">
        <button class="sketch-btn cancel" (click)="onCancel()">
          {{ data.cancelText || 'Cancelar' }}
        </button>
        <button class="sketch-btn confirm" (click)="onConfirm()">
          {{ data.confirmText || 'Eliminar' }}
        </button>
      </div>
    </div>
  `,
  styles: [`
    .confirm-dialog-container {
      padding: 32px;
      background: var(--bg-app);
      max-width: 400px;
      display: flex;
      flex-direction: column;
      gap: 24px;
    }

    .dialog-header {
      display: flex;
      align-items: center;
      gap: 16px;
    }

    .warn-icon {
      color: #ef4444;
      font-size: 32px;
      width: 32px;
      height: 32px;
    }

    h3 {
      margin: 0;
      font-size: 1.5rem;
      font-weight: 700;
      letter-spacing: -1px;
    }

    .dialog-body p {
      margin: 0;
      color: var(--text-secondary);
      line-height: 1.5;
      font-size: 1.1rem;
    }

    .dialog-footer {
      display: flex;
      justify-content: flex-end;
      gap: 16px;
      margin-top: 8px;
    }

    .sketch-btn {
      padding: 10px 20px;
      font-family: inherit;
      font-weight: 700;
      cursor: pointer;
      border: 2px solid var(--border-color);
      background: transparent;
      border-radius: 255px 15px 225px 15px / 15px 225px 15px 255px;
      transition: transform 0.2s;
    }

    .sketch-btn:hover {
      transform: translateY(-2px);
    }

    .sketch-btn.confirm {
      background: #ef4444;
      color: white;
      border-color: #ef4444;
    }

    .sketch-btn.cancel {
      color: var(--text-primary);
    }
  `]
})
export class ConfirmDialogComponent {
  readonly data = inject<ConfirmDialogData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<ConfirmDialogComponent>);

  onConfirm(): void {
    this.dialogRef.close(true);
  }

  onCancel(): void {
    this.dialogRef.close(false);
  }
}
