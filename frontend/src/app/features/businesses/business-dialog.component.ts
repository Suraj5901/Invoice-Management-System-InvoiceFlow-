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
import { Business, InvoiceTemplateType } from '../../core/models/models';
import { GST_RATES, INDIAN_STATES } from '../../core/constants/indian-states';

@Component({
  selector: 'app-business-dialog',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatDialogModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatCheckboxModule, MatButtonModule
  ],
  template: `
    <h2 mat-dialog-title>{{ data ? 'Edit Business' : 'Create New Business' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content style="max-height:70vh;overflow-y:auto;">
        <div class="section-sub">Business Profile</div>
        <div class="form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Business Name</mat-label>
            <input matInput formControlName="name" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Legal Name / Tagline</mat-label>
            <input matInput formControlName="legalName" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>GSTIN</mat-label>
            <input matInput formControlName="gstin" style="text-transform:uppercase;" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Default Invoice Template</mat-label>
            <mat-select formControlName="defaultInvoiceTemplate">
              <mat-option value="PROFESSIONAL_BLUE">Professional Blue (Apex Standard)</mat-option>
              <mat-option value="AR_ENGINEERING_CLASSIC">A.R. ENGINEERING Classic (B&amp;W)</mat-option>
            </mat-select>
          </mat-form-field>
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Address</mat-label>
            <input matInput formControlName="address" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>City</mat-label>
            <input matInput formControlName="city" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>State (GST Origin)</mat-label>
            <mat-select formControlName="state">
              <mat-option *ngFor="let s of states" [value]="s">{{ s }}</mat-option>
            </mat-select>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>PIN Code</mat-label>
            <input matInput formControlName="pincode" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Invoice Prefix</mat-label>
            <input matInput formControlName="invoicePrefix" style="text-transform:uppercase;" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Email</mat-label>
            <input matInput type="email" formControlName="email" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Phone</mat-label>
            <input matInput formControlName="phone" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Default GST Rate (%)</mat-label>
            <mat-select formControlName="defaultGstRate">
              <mat-option *ngFor="let r of gstRates" [value]="r">{{ r }}%</mat-option>
            </mat-select>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Payment Terms (Days)</mat-label>
            <input matInput type="number" formControlName="defaultPaymentTermsDays" />
          </mat-form-field>
        </div>

        <div class="section-sub">Bank Details</div>
        <div class="form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Bank Name</mat-label>
            <input matInput formControlName="bankName" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Branch</mat-label>
            <input matInput formControlName="bankBranch" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Account Number</mat-label>
            <input matInput formControlName="bankAccountNo" />
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>IFSC</mat-label>
            <input matInput formControlName="bankIfsc" style="text-transform:uppercase;" />
          </mat-form-field>
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Terms &amp; Conditions</mat-label>
            <textarea matInput rows="3" formControlName="termsAndConditions"></textarea>
          </mat-form-field>
          <div class="full-width" style="display:flex;align-items:center;gap:12px;">
            <label style="font-size:13px;color:#475569;">Logo (optional, PNG/JPG ≤ 300KB):</label>
            <input type="file" accept="image/png,image/jpeg" (change)="onLogoSelected($event)" />
          </div>
          <div class="full-width"><mat-checkbox formControlName="active">Business Active</mat-checkbox></div>
        </div>

        <ng-container *ngIf="!data">
          <div class="section-sub">Initial Business Administrator Account</div>
          <div class="form-grid">
            <mat-form-field appearance="outline">
              <mat-label>Admin Username</mat-label>
              <input matInput formControlName="adminUsername" />
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Admin Full Name</mat-label>
              <input matInput formControlName="adminFullName" />
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Admin Email</mat-label>
              <input matInput type="email" formControlName="adminEmail" />
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Temporary Password</mat-label>
              <input matInput type="password" formControlName="adminPassword" />
            </mat-form-field>
          </div>
        </ng-container>
      </mat-dialog-content>
      <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
        <button mat-button type="button" (click)="dialogRef.close()">Cancel</button>
        <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
          {{ saving ? 'Saving...' : (data ? 'Update Business' : 'Create Business & Admin') }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
  styles: [`
    .section-sub {
      font-size: 12px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.05em;
      color: var(--ims-primary); margin: 12px 0 8px; padding-bottom: 4px; border-bottom: 1px solid #e2e8f0;
    }
  `]
})
export class BusinessDialogComponent {
  states = INDIAN_STATES;
  gstRates = GST_RATES;
  saving = false;
  logoData: string | undefined;
  form;

  constructor(
    private fb: FormBuilder,
    private api: ApiService,
    private notify: NotificationService,
    public dialogRef: MatDialogRef<BusinessDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: Business | null
  ) {
    this.logoData = data?.logoData;
    this.form = this.fb.group({
      name: [data?.name ?? '', Validators.required],
      legalName: [data?.legalName ?? ''],
      gstin: [data?.gstin ?? ''],
      address: [data?.address ?? '', Validators.required],
      city: [data?.city ?? '', Validators.required],
      state: [data?.state ?? 'Maharashtra', Validators.required],
      pincode: [data?.pincode ?? ''],
      email: [data?.email ?? '', Validators.email],
      phone: [data?.phone ?? ''],
      bankName: [data?.bankName ?? ''],
      bankBranch: [data?.bankBranch ?? ''],
      bankAccountNo: [data?.bankAccountNo ?? ''],
      bankIfsc: [data?.bankIfsc ?? ''],
      termsAndConditions: [data?.termsAndConditions ?? ''],
      defaultGstRate: [data ? Number(data.defaultGstRate) : 18],
      defaultPaymentTermsDays: [data?.defaultPaymentTermsDays ?? 15, [Validators.required, Validators.min(1)]],
      defaultInvoiceTemplate: [(data?.defaultInvoiceTemplate ?? 'PROFESSIONAL_BLUE') as InvoiceTemplateType],
      invoicePrefix: [data?.invoicePrefix ?? 'INV', Validators.required],
      active: [data?.active ?? true],
      adminUsername: ['', data ? [] : [Validators.required, Validators.minLength(3)]],
      adminFullName: ['', data ? [] : [Validators.required]],
      adminEmail: ['', data ? [] : [Validators.required, Validators.email]],
      adminPassword: ['', data ? [] : [Validators.required, Validators.minLength(6)]]
    });
  }

  onLogoSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    if (file.size > 300 * 1024) {
      this.notify.error('Logo must be 300 KB or smaller.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => this.logoData = reader.result as string;
    reader.readAsDataURL(file);
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const raw = this.form.value;
    const basePayload = {
      name: raw.name!,
      legalName: raw.legalName || undefined,
      gstin: raw.gstin ? raw.gstin.toUpperCase() : undefined,
      address: raw.address!,
      city: raw.city!,
      state: raw.state!,
      pincode: raw.pincode || undefined,
      email: raw.email || undefined,
      phone: raw.phone || undefined,
      logoData: this.logoData,
      bankName: raw.bankName || undefined,
      bankBranch: raw.bankBranch || undefined,
      bankAccountNo: raw.bankAccountNo || undefined,
      bankIfsc: raw.bankIfsc ? raw.bankIfsc.toUpperCase() : undefined,
      termsAndConditions: raw.termsAndConditions || undefined,
      defaultGstRate: Number(raw.defaultGstRate),
      defaultPaymentTermsDays: Number(raw.defaultPaymentTermsDays),
      defaultInvoiceTemplate: raw.defaultInvoiceTemplate,
      invoicePrefix: raw.invoicePrefix!.toUpperCase(),
      active: !!raw.active
    };

    const req$ = this.data
      ? this.api.updateBusiness(this.data.id, basePayload)
      : this.api.createBusiness({
          ...basePayload,
          adminUsername: raw.adminUsername!,
          adminFullName: raw.adminFullName!,
          adminEmail: raw.adminEmail!,
          adminPassword: raw.adminPassword!
        });

    req$.subscribe({
      next: () => {
        this.notify.success(this.data ? 'Business updated.' : 'Business & initial admin created.');
        this.dialogRef.close(true);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to save business'));
      }
    });
  }
}
