import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { INDIAN_STATES } from '../../core/constants/indian-states';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatFormFieldModule, MatInputModule,
    MatSelectModule, MatButtonModule, MatIconModule, MatProgressBarModule
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Business Settings</h1>
          <p class="subtitle">Configure seller company info, GSTIN, state (used for CGST/SGST vs IGST), and invoice prefix</p>
        </div>
      </div>

      <mat-progress-bar *ngIf="loading" mode="indeterminate" style="margin-bottom:16px;"></mat-progress-bar>

      <form [formGroup]="form" (ngSubmit)="save()" class="card-surface" style="padding:24px;max-width:920px;">
        <h3 style="margin:0 0 14px;font-size:15px;font-weight:700;">Company &amp; Tax Information</h3>
        <div class="form-grid">
          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Company / Legal Business Name</mat-label>
            <input matInput formControlName="companyName" />
          </mat-form-field>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Registered Address</mat-label>
            <input matInput formControlName="address" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>City</mat-label>
            <input matInput formControlName="city" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Seller State (GST Origin)</mat-label>
            <mat-select formControlName="state">
              <mat-option *ngFor="let s of states" [value]="s">{{ s }}</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Pincode</mat-label>
            <input matInput formControlName="pincode" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Company GSTIN</mat-label>
            <input matInput formControlName="gstin" style="text-transform:uppercase;" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Phone</mat-label>
            <input matInput formControlName="phone" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Email</mat-label>
            <input matInput type="email" formControlName="email" />
          </mat-form-field>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Website</mat-label>
            <input matInput formControlName="website" />
          </mat-form-field>
        </div>

        <h3 style="margin:22px 0 14px;font-size:15px;font-weight:700;">Invoicing &amp; Bank Details</h3>
        <div class="form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Invoice Number Prefix</mat-label>
            <input matInput formControlName="invoicePrefix" style="text-transform:uppercase;" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Default Payment Terms (Days)</mat-label>
            <input matInput type="number" min="1" formControlName="defaultPaymentTermsDays" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Bank Name</mat-label>
            <input matInput formControlName="bankName" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Account Number</mat-label>
            <input matInput formControlName="bankAccountNo" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>IFSC Code</mat-label>
            <input matInput formControlName="bankIfsc" style="text-transform:uppercase;" />
          </mat-form-field>

          <div class="next-seq">
            Next invoice sequence: <strong>#{{ nextSeq }}</strong>
          </div>

          <mat-form-field appearance="outline" class="full-width">
            <mat-label>Terms &amp; Conditions (printed on PDF)</mat-label>
            <textarea matInput rows="4" formControlName="termsAndConditions"></textarea>
          </mat-form-field>
        </div>

        <div style="display:flex;justify-content:flex-end;margin-top:16px;">
          <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
            <mat-icon>save</mat-icon>
            {{ saving ? 'Saving...' : 'Save Settings' }}
          </button>
        </div>
      </form>
    </div>
  `,
  styles: [`
    .next-seq {
      display: flex;
      align-items: center;
      padding: 12px 14px;
      background: #f8fafc;
      border: 1px solid var(--ims-border);
      border-radius: 8px;
      font-size: 13px;
      color: var(--ims-text-muted);
      gap: 6px;
      strong { color: var(--ims-text); }
    }
  `]
})
export class SettingsComponent implements OnInit {
  states = INDIAN_STATES;
  loading = true;
  saving = false;
  nextSeq = 1;

  form;

  constructor(private fb: FormBuilder, private api: ApiService, private notify: NotificationService) {
    this.form = this.fb.group({
      companyName: ['', Validators.required],
      address: ['', Validators.required],
      city: ['', Validators.required],
      state: ['Maharashtra', Validators.required],
      pincode: [''],
      phone: [''],
      email: ['', Validators.email],
      website: [''],
      gstin: [''],
      invoicePrefix: ['IMS', Validators.required],
      defaultPaymentTermsDays: [15, [Validators.required, Validators.min(1)]],
      bankName: [''],
      bankAccountNo: [''],
      bankIfsc: [''],
      termsAndConditions: ['']
    });
  }

  ngOnInit(): void {
    this.api.getSettings().subscribe({
      next: s => {
        this.nextSeq = s.nextInvoiceNumber;
        this.form.patchValue({
          companyName: s.companyName,
          address: s.address,
          city: s.city,
          state: s.state,
          pincode: s.pincode || '',
          phone: s.phone || '',
          email: s.email || '',
          website: s.website || '',
          gstin: s.gstin || '',
          invoicePrefix: s.invoicePrefix,
          defaultPaymentTermsDays: s.defaultPaymentTermsDays,
          bankName: s.bankName || '',
          bankAccountNo: s.bankAccountNo || '',
          bankIfsc: s.bankIfsc || '',
          termsAndConditions: s.termsAndConditions || ''
        });
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load settings'));
      }
    });
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const raw = this.form.value;
    this.api.updateSettings({
      companyName: raw.companyName!,
      address: raw.address!,
      city: raw.city!,
      state: raw.state!,
      pincode: raw.pincode || undefined,
      phone: raw.phone || undefined,
      email: raw.email || undefined,
      website: raw.website || undefined,
      gstin: raw.gstin ? raw.gstin.toUpperCase() : undefined,
      invoicePrefix: raw.invoicePrefix!.toUpperCase(),
      defaultPaymentTermsDays: Number(raw.defaultPaymentTermsDays),
      bankName: raw.bankName || undefined,
      bankAccountNo: raw.bankAccountNo || undefined,
      bankIfsc: raw.bankIfsc ? raw.bankIfsc.toUpperCase() : undefined,
      termsAndConditions: raw.termsAndConditions || undefined
    }).subscribe({
      next: s => {
        this.saving = false;
        this.nextSeq = s.nextInvoiceNumber;
        this.notify.success('Business settings updated.');
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to update settings'));
      }
    });
  }
}
