import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-change-password-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>Change Password</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content style="display:flex;flex-direction:column;gap:8px;padding-top:8px;">
        <mat-form-field appearance="outline">
          <mat-label>Current Password</mat-label>
          <input matInput type="password" formControlName="currentPassword" />
          <mat-error>Required</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>New Password</mat-label>
          <input matInput type="password" formControlName="newPassword" />
          <mat-error>Minimum 6 characters</mat-error>
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
        <button mat-button type="button" (click)="dialogRef.close()">Cancel</button>
        <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
          {{ saving ? 'Updating...' : 'Update Password' }}
        </button>
      </mat-dialog-actions>
    </form>
  `
})
export class ChangePasswordDialogComponent {
  saving = false;
  form;

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private notify: NotificationService,
    public dialogRef: MatDialogRef<ChangePasswordDialogComponent>
  ) {
    this.form = this.fb.group({
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  submit(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const { currentPassword, newPassword } = this.form.value;
    this.auth.changePassword(currentPassword!, newPassword!).subscribe({
      next: () => {
        this.notify.success('Password updated successfully.');
        this.dialogRef.close(true);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to update password'));
      }
    });
  }
}
