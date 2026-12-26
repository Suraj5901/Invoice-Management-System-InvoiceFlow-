import { Component, Inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { InvoiceSummary, PaymentMethod } from '../../core/models/models';
import { PAYMENT_METHODS } from '../../core/constants/indian-states';
import { InrPipe } from '../../shared/pipes/inr.pipe';

export interface RecordPaymentDialogData {
  invoice?: {
    id: number;
    invoiceNumber: string;
    customerName: string;
    grandTotal: number;
    paidAmount: number;
    balanceAmount: number;
  };
  openInvoices?: InvoiceSummary[];
}

@Component({
  selector: 'app-record-payment-dialog',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatDialogModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, InrPipe
  ],
  template: `
    <h2 mat-dialog-title>Record Payment</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content style="display:flex;flex-direction:column;gap:10px;padding-top:8px;">
        <div *ngIf="selectedInvoice" class="summary-box">
          <div><strong>{{ selectedInvoice.invoiceNumber }}</strong> &bull; {{ selectedInvoice.customerName }}</div>
          <div style="display:flex;justify-content:space-between;margin-top:6px;font-size:13px;">
            <span>Total: <strong class="tabular-nums">{{ selectedInvoice.grandTotal | inr }}</strong></span>
            <span>Paid: <strong class="tabular-nums" style="color:#15803d;">{{ selectedInvoice.paidAmount | inr }}</strong></span>
            <span>Balance: <strong class="tabular-nums" style="color:#b91c1c;">{{ selectedInvoice.balanceAmount | inr }}</strong></span>
          </div>
        </div>

        <mat-form-field *ngIf="!data.invoice" appearance="outline">
          <mat-label>Select Invoice</mat-label>
          <mat-select formControlName="invoiceId" (selectionChange)="onInvoiceChange($event.value)">
            <mat-option *ngFor="let inv of data.openInvoices" [value]="inv.id">
              {{ inv.invoiceNumber }} — {{ inv.customerName }} (Due: {{ inv.balanceAmount | inr }})
            </mat-option>
          </mat-select>
          <mat-error>Select an invoice</mat-error>
        </mat-form-field>

        <div class="form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Payment Date</mat-label>
            <input matInput type="date" formControlName="paymentDate" />
            <mat-error>Date is required</mat-error>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Amount (₹)</mat-label>
            <input matInput type="number" step="0.01" formControlName="amount" />
            <mat-error *ngIf="form.get('amount')?.hasError('required')">Amount is required</mat-error>
            <mat-error *ngIf="form.get('amount')?.hasError('min')">Must be greater than 0</mat-error>
            <mat-error *ngIf="form.get('amount')?.hasError('max')">Cannot exceed balance due</mat-error>
          </mat-form-field>
        </div>

        <div style="display:flex;gap:8px;margin-top:-6px;" *ngIf="selectedInvoice">
          <button mat-stroked-button type="button" (click)="setAmount(selectedInvoice.balanceAmount)">
            Pay Full ({{ selectedInvoice.balanceAmount | inr }})
          </button>
          <button mat-stroked-button type="button" (click)="setAmount(+(selectedInvoice.balanceAmount / 2).toFixed(2))">
            Pay 50%
          </button>
        </div>

        <mat-form-field appearance="outline">
          <mat-label>Payment Method</mat-label>
          <mat-select formControlName="paymentMethod">
            <mat-option *ngFor="let m of methods" [value]="m.value">{{ m.label }}</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Transaction Reference (UTR / Cheque / Receipt #)</mat-label>
          <input matInput formControlName="transactionReference" placeholder="e.g. UPI-1234567890" />
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Notes (Optional)</mat-label>
          <textarea matInput rows="2" formControlName="notes"></textarea>
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end" style="padding:12px 24px 18px;">
        <button mat-button type="button" (click)="dialogRef.close()">Cancel</button>
        <button mat-flat-button class="btn-primary" type="submit" [disabled]="form.invalid || saving">
          {{ saving ? 'Recording...' : 'Save Payment' }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
  styles: [`
    .summary-box {
      background: #f8fafc;
      border: 1px solid #e2e8f0;
      border-radius: 8px;
      padding: 12px 14px;
      font-size: 13.5px;
    }
  `]
})
export class RecordPaymentDialogComponent {
  methods = PAYMENT_METHODS;
  saving = false;
  selectedInvoice: RecordPaymentDialogData['invoice'] | null = null;
  form;

  constructor(
    private fb: FormBuilder,
    private api: ApiService,
    private notify: NotificationService,
    public dialogRef: MatDialogRef<RecordPaymentDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: RecordPaymentDialogData
  ) {
    this.selectedInvoice = this.data.invoice || null;
    this.form = this.fb.group({
      invoiceId: [this.data.invoice?.id ?? null, Validators.required],
      paymentDate: [new Date().toISOString().substring(0, 10), Validators.required],
      amount: [
        this.data.invoice?.balanceAmount ?? null,
        [Validators.required, Validators.min(0.01), ...(this.data.invoice ? [Validators.max(this.data.invoice.balanceAmount)] : [])]
      ],
      paymentMethod: ['UPI' as PaymentMethod, Validators.required],
      transactionReference: [''],
      notes: ['']
    });
  }

  onInvoiceChange(id: number): void {
    const found = this.data.openInvoices?.find(i => i.id === id) || null;
    this.selectedInvoice = found;
    if (found) {
      const amtCtrl = this.form.get('amount')!;
      amtCtrl.setValidators([Validators.required, Validators.min(0.01), Validators.max(found.balanceAmount)]);
      amtCtrl.setValue(found.balanceAmount);
      amtCtrl.updateValueAndValidity();
    }
  }

  setAmount(amt: number): void {
    this.form.get('amount')?.setValue(amt);
    this.form.get('amount')?.markAsTouched();
  }

  save(): void {
    if (this.form.invalid) return;
    this.saving = true;
    const raw = this.form.value;
    this.api.recordPayment({
      invoiceId: Number(raw.invoiceId),
      paymentDate: raw.paymentDate!,
      amount: Number(raw.amount),
      paymentMethod: raw.paymentMethod as PaymentMethod,
      transactionReference: raw.transactionReference || undefined,
      notes: raw.notes || undefined
    }).subscribe({
      next: () => {
        this.notify.success('Payment recorded and invoice status updated.');
        this.dialogRef.close(true);
      },
      error: err => {
        this.saving = false;
        this.notify.error(this.notify.extractError(err, 'Failed to record payment'));
      }
    });
  }
}
