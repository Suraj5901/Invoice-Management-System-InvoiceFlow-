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
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { Business, User } from '../../core/models/models';

export interface UserDialogData {
  user: User | null;
  businesses: Business[];
}

@Component({
  selector: 'app-user-dialog',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatDialogModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatCheckboxModule, MatButtonModule
  ],
  template: `
    <h2 mat-dialog-title>{{ user ? 'Edit User' : 'Add User' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content style="display:flex;flex-direction:column;gap:8px;padding-top:8px;">
        <mat-form-field appearance="outline" *ngIf="!user">
          <mat-label>Username</mat-label>
          <input matInput formControlName="username" />
          <mat-error>3 to 50 characters required</mat-error>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Full Name</mat-label>
          <input matInput formControlName="fullName" />
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Email</mat-label>
          <input matInput type="email" formControlName="email" />
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>{{ user ? 'Reset Password (optional)' : 'Temporary Password' }}</mat-label>
          <input matInput type="password" formControlName="password" />
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Role</mat-label>
          <mat-select formControlName="role">
            <mat-option *ngIf="auth.isSuperAdmin()" value="ROLE_SUPER_ADMIN">Super Admin (Platform)</mat-option>
            <mat-option *ngIf="auth.isSuperAdmin()" value="ROLE_BUSINESS_ADMIN">Business Admin</mat-option>
            <mat-option value="ROLE_BUSINESS_STAFF">Business Staff</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline" *ngIf="auth.isSuperAdmin() && !user && form.value.role !== 'ROLE_SUPER_ADMIN'">
          <mat-label>Assigned Business</mat-label>
          <mat-select formControlName="businessId">
            <mat-option *ngFor="let b of data.businesses" [value]="b.id">{{ b.name }}</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-checkbox formControlName="active">Account Active</mat-checkbox>
      </mat-dialog-content>
      <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
        <button mat-button type="button" (click)="dialogRef.close()">Cancel</button>
        <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
          {{ saving ? 'Saving...' : (user ? 'Update User' : 'Create User') }}
        </button>
      </mat-dialog-actions>
    </form>
  `
})
export class UserDialogComponent {
  saving = false;
  user: User | null;
  form;

  constructor(
    private fb: FormBuilder,
    private api: ApiService,
    public auth: AuthService,
    private notify: NotificationService,
    public dialogRef: MatDialogRef<UserDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: UserDialogData
  ) {
    this.user = data.user;
    const defaultRole = this.user?.roles?.[0] ?? 'ROLE_BUSINESS_STAFF';
    this.form = this.fb.group({
      username: [this.user?.username ?? '', this.user ? [] : [Validators.required, Validators.minLength(3)]],
      fullName: [this.user?.fullName ?? '', Validators.required],
      email: [this.user?.email ?? '', [Validators.required, Validators.email]],
      password: ['', this.user ? [Validators.minLength(6)] : [Validators.required, Validators.minLength(6)]],
      role: [defaultRole, Validators.required],
      businessId: [this.user?.businessId ?? (data.businesses[0]?.id ?? null)],
      active: [this.user?.active ?? true]
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const raw = this.form.value;

    const req$ = this.user
      ? this.api.updateUser(this.user.id, {
          fullName: raw.fullName!,
          email: raw.email!,
          newPassword: raw.password || undefined,
          roles: [raw.role!],
          active: !!raw.active
        })
      : this.api.createUser({
          businessId: this.auth.isSuperAdmin() && raw.role !== 'ROLE_SUPER_ADMIN' ? Number(raw.businessId) : undefined,
          username: raw.username!,
          fullName: raw.fullName!,
          email: raw.email!,
          password: raw.password!,
          roles: [raw.role!],
          active: !!raw.active
        });

    req$.subscribe({
      next: () => {
        this.notify.success(this.user ? 'User updated.' : 'User created.');
        this.dialogRef.close(true);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to save user'));
      }
    });
  }
}
