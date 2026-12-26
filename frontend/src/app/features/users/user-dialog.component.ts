import { Component, Inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatButtonModule } from '@angular/material/button';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { User } from '../../core/models/models';

@Component({
  selector: 'app-user-dialog',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatDialogModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatCheckboxModule, MatButtonModule
  ],
  template: `
    <h2 mat-dialog-title>{{ data ? 'Edit User' : 'Add User' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content style="display:flex;flex-direction:column;gap:8px;padding-top:8px;">
        <mat-form-field appearance="outline" *ngIf="!data">
          <mat-label>Username</mat-label>
          <input matInput formControlName="username" />
          <mat-error>3 to 50 characters required</mat-error>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Full Name</mat-label>
          <input matInput formControlName="fullName" />
          <mat-error>Full name is required</mat-error>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Email</mat-label>
          <input matInput type="email" formControlName="email" />
          <mat-error>Valid email is required</mat-error>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>{{ data ? 'New Password (leave blank to keep current)' : 'Password' }}</mat-label>
          <input matInput type="password" formControlName="password" />
          <mat-error>Minimum 6 characters</mat-error>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Role</mat-label>
          <mat-select formControlName="role">
            <mat-option value="ROLE_ADMIN">Admin (Full Access)</mat-option>
            <mat-option value="ROLE_STAFF">Staff (Customers, View Products, Invoices, Payments)</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-checkbox formControlName="active">Account Active</mat-checkbox>
      </mat-dialog-content>
      <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
        <button mat-button type="button" (click)="dialogRef.close()">Cancel</button>
        <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
          {{ saving ? 'Saving...' : (data ? 'Update User' : 'Create User') }}
        </button>
      </mat-dialog-actions>
    </form>
  `
})
export class UserDialogComponent {
  saving = false;

  form;

  constructor(
    private fb: FormBuilder,
    private api: ApiService,
    private notify: NotificationService,
    public dialogRef: MatDialogRef<UserDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: User | null
  ) {
    this.form = this.fb.group({
      username: [this.data?.username ?? '', this.data ? [] : [Validators.required, Validators.minLength(3)]],
      fullName: [this.data?.fullName ?? '', Validators.required],
      email: [this.data?.email ?? '', [Validators.required, Validators.email]],
      password: ['', this.data ? [Validators.minLength(6)] : [Validators.required, Validators.minLength(6)]],
      role: [this.data?.roles?.includes('ROLE_ADMIN') ? 'ROLE_ADMIN' : 'ROLE_STAFF', Validators.required],
      active: [this.data?.active ?? true]
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const raw = this.form.value;

    const req$ = this.data
      ? this.api.updateUser(this.data.id, {
          fullName: raw.fullName!,
          email: raw.email!,
          newPassword: raw.password || undefined,
          roles: [raw.role!],
          active: !!raw.active
        })
      : this.api.createUser({
          username: raw.username!,
          fullName: raw.fullName!,
          email: raw.email!,
          password: raw.password!,
          roles: [raw.role!],
          active: !!raw.active
        });

    req$.subscribe({
      next: () => {
        this.notify.success(this.data ? 'User updated.' : 'User created.');
        this.dialogRef.close(true);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to save user'));
      }
    });
  }
}
