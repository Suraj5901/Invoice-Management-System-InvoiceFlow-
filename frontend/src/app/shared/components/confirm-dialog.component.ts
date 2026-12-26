import { Component, Inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

export interface ConfirmDialogData {
  title: string;
  message: string;
  confirmLabel?: string;
  cancelLabel?: string;
  danger?: boolean;
}

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [CommonModule, MatDialogModule, MatButtonModule, MatIconModule],
  template: `
    <h2 mat-dialog-title style="display:flex;align-items:center;gap:10px;">
      <mat-icon [style.color]="data.danger ? '#b91c1c' : '#4f46e5'">
        {{ data.danger ? 'warning_amber' : 'help_outline' }}
      </mat-icon>
      {{ data.title }}
    </h2>
    <mat-dialog-content>
      <p style="margin:0;color:#475569;font-size:14px;line-height:1.5;">{{ data.message }}</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
      <button mat-button (click)="dialogRef.close(false)">{{ data.cancelLabel || 'Cancel' }}</button>
      <button mat-flat-button
              [style.background-color]="data.danger ? '#b91c1c' : '#4f46e5'"
              style="color:#fff;"
              (click)="dialogRef.close(true)">
        {{ data.confirmLabel || 'Confirm' }}
      </button>
    </mat-dialog-actions>
  `
})
export class ConfirmDialogComponent {
  constructor(
    public dialogRef: MatDialogRef<ConfirmDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: ConfirmDialogData
  ) {}
}
