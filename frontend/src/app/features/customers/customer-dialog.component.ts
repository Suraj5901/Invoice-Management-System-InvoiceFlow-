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
import { Customer } from '../../core/models/models';
import { INDIAN_STATES } from '../../core/constants/indian-states';

@Component({
  selector: 'app-customer-dialog',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatDialogModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatCheckboxModule, MatButtonModule
  ],
  template: `
    <h2 mat-dialog-title>{{ data ? 'Edit Customer' : 'Add Customer' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <div class="form-grid" style="padding-top:6px;">
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Customer / Business Name</mat-label>
            <input matInput formControlName="name" />
            <mat-error>Name is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Mobile Number</mat-label>
            <input matInput formControlName="mobile" placeholder="e.g. 9820112233" />
            <mat-error>Valid mobile number required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Email</mat-label>
            <input matInput type="email" formControlName="email" />
            <mat-error>Enter a valid email</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Street Address</mat-label>
            <input matInput formControlName="address" />
            <mat-error>Address is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>City</mat-label>
            <input matInput formControlName="city" />
            <mat-error>City is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>State (determines GST type)</mat-label>
            <mat-select formControlName="state">
              <mat-option *ngFor="let s of states" [value]="s">{{ s }}</mat-option>
            </mat-select>
            <mat-error>State is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Pincode</mat-label>
            <input matInput formControlName="pincode" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>GSTIN (Optional)</mat-label>
            <input matInput formControlName="gstin" placeholder="27AADCS1234F1Z5" style="text-transform:uppercase;" />
            <mat-error>Invalid 15-character GSTIN</mat-error>
          </mat-form-field>

          <div class="full-width" style="padding:4px 0;">
            <mat-checkbox formControlName="active">Active customer</mat-checkbox>
          </div>
        </div>
      </mat-dialog-content>
      <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
        <button mat-button type="button" (click)="dialogRef.close()">Cancel</button>
        <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
          {{ saving ? 'Saving...' : (data ? 'Update Customer' : 'Create Customer') }}
        </button>
      </mat-dialog-actions>
    </form>
  `
})
export class CustomerDialogComponent {
  states = INDIAN_STATES;
  saving = false;

  form;

  constructor(
    private fb: FormBuilder,
    private api: ApiService,
    private notify: NotificationService,
    public dialogRef: MatDialogRef<CustomerDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: Customer | null
  ) {
    this.form = this.fb.group({
      name: [this.data?.name ?? '', Validators.required],
      mobile: [this.data?.mobile ?? '', [Validators.required, Validators.pattern(/^[0-9+\-\s]{8,20}$/)]],
      email: [this.data?.email ?? '', Validators.email],
      address: [this.data?.address ?? '', Validators.required],
      city: [this.data?.city ?? '', Validators.required],
      state: [this.data?.state ?? 'Maharashtra', Validators.required],
      pincode: [this.data?.pincode ?? ''],
      gstin: [this.data?.gstin ?? '', Validators.pattern(/^$|^([0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1})$/i)],
      active: [this.data?.active ?? true]
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const raw = this.form.value;
    const payload = {
      name: raw.name!,
      mobile: raw.mobile!,
      email: raw.email || undefined,
      address: raw.address!,
      city: raw.city!,
      state: raw.state!,
      pincode: raw.pincode || undefined,
      gstin: raw.gstin ? raw.gstin.toUpperCase() : undefined,
      active: !!raw.active
    };

    const req$ = this.data
      ? this.api.updateCustomer(this.data.id, payload)
      : this.api.createCustomer(payload);

    req$.subscribe({
      next: () => {
        this.notify.success(this.data ? 'Customer updated.' : 'Customer created.');
        this.dialogRef.close(true);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to save customer'));
      }
    });
  }
}
