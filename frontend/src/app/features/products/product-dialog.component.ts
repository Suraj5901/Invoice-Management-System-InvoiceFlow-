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
import { Product } from '../../core/models/models';
import { GST_RATES } from '../../core/constants/indian-states';

@Component({
  selector: 'app-product-dialog',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatDialogModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatCheckboxModule, MatButtonModule
  ],
  template: `
    <h2 mat-dialog-title>{{ data ? 'Edit Product / Service' : 'Add Product / Service' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <div class="form-grid" style="padding-top:6px;">
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Product / Service Name</mat-label>
            <input matInput formControlName="name" />
            <mat-error>Name is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Product Code</mat-label>
            <input matInput formControlName="productCode" placeholder="PRD-001" style="text-transform:uppercase;" />
            <mat-error>Product code is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>HSN / SAC Code</mat-label>
            <input matInput formControlName="hsnSacCode" placeholder="e.g. 998314" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Unit Price (₹)</mat-label>
            <input matInput type="number" step="0.01" formControlName="unitPrice" />
            <mat-error>Enter a price greater than 0</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>GST Rate (%)</mat-label>
            <mat-select formControlName="gstRate">
              <mat-option *ngFor="let r of gstRates" [value]="r">{{ r }}%</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Unit</mat-label>
            <input matInput formControlName="unit" placeholder="Nos, Hour, License, Month" />
            <mat-error>Unit is required</mat-error>
          </mat-form-field>

          <div style="display:flex;align-items:center;">
            <mat-checkbox formControlName="active">Active in catalog</mat-checkbox>
          </div>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Description</mat-label>
            <textarea matInput rows="2" formControlName="description"></textarea>
          </mat-form-field>
        </div>
      </mat-dialog-content>
      <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
        <button mat-button type="button" (click)="dialogRef.close()">Cancel</button>
        <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
          {{ saving ? 'Saving...' : (data ? 'Update Product' : 'Create Product') }}
        </button>
      </mat-dialog-actions>
    </form>
  `
})
export class ProductDialogComponent {
  gstRates = GST_RATES;
  saving = false;

  form;

  constructor(
    private fb: FormBuilder,
    private api: ApiService,
    private notify: NotificationService,
    public dialogRef: MatDialogRef<ProductDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: Product | null
  ) {
    this.form = this.fb.group({
      name: [this.data?.name ?? '', Validators.required],
      productCode: [this.data?.productCode ?? '', Validators.required],
      hsnSacCode: [this.data?.hsnSacCode ?? ''],
      unitPrice: [this.data?.unitPrice ?? null, [Validators.required, Validators.min(0.01)]],
      gstRate: [this.data ? Number(this.data.gstRate) : 18, Validators.required],
      unit: [this.data?.unit ?? 'Nos', Validators.required],
      description: [this.data?.description ?? ''],
      active: [this.data?.active ?? true]
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const raw = this.form.value;
    const payload = {
      name: raw.name!,
      productCode: raw.productCode!.toUpperCase(),
      hsnSacCode: raw.hsnSacCode || undefined,
      unitPrice: Number(raw.unitPrice),
      gstRate: Number(raw.gstRate),
      unit: raw.unit!,
      description: raw.description || undefined,
      active: !!raw.active
    };

    const req$ = this.data
      ? this.api.updateProduct(this.data.id, payload)
      : this.api.createProduct(payload);

    req$.subscribe({
      next: () => {
        this.notify.success(this.data ? 'Product updated.' : 'Product created.');
        this.dialogRef.close(true);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to save product'));
      }
    });
  }
}
