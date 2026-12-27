import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatDialog } from '@angular/material/dialog';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { BusinessSettings, InvoiceDetail } from '../../core/models/models';
import { InrPipe } from '../../shared/pipes/inr.pipe';
import { RecordPaymentDialogComponent } from '../payments/record-payment-dialog.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-invoice-detail',
  standalone: true,
  imports: [CommonModule, RouterModule, MatButtonModule, MatIconModule, MatProgressBarModule, InrPipe],
  template: `
    <div class="page-container">
      <div class="page-header no-print">
        <div style="display:flex;align-items:center;gap:12px;">
          <button mat-icon-button routerLink="/invoices"><mat-icon>arrow_back</mat-icon></button>
          <div>
            <h1>{{ invoice?.invoiceNumber || 'Invoice Details' }}</h1>
            <p class="subtitle" *ngIf="invoice">
              {{ invoice.customerName }} &bull;
              <span class="status-badge" [ngClass]="'status-' + invoice.status.toLowerCase()">
                {{ invoice.status.replace('_', ' ') }}
              </span>
            </p>
          </div>
        </div>
        <div class="action-group" *ngIf="invoice">
          <button mat-stroked-button (click)="togglePdfPreview()">
            <mat-icon>{{ showPdf ? 'description' : 'preview' }}</mat-icon>
            {{ showPdf ? 'Invoice View' : 'PDF Preview' }}
          </button>
          <button mat-stroked-button (click)="downloadPdf()">
            <mat-icon>download</mat-icon> Download PDF
          </button>
          <button mat-stroked-button (click)="printPage()">
            <mat-icon>print</mat-icon> Print
          </button>
          <button *ngIf="invoice.status === 'DRAFT'" mat-flat-button class="btn-primary" (click)="finalize()">
            <mat-icon>publish</mat-icon> Issue Invoice
          </button>
          <button *ngIf="canRecordPayment()" mat-flat-button style="background:#15803d;color:#fff;" (click)="recordPayment()">
            <mat-icon>payments</mat-icon> Record Payment
          </button>
          <button *ngIf="invoice.status !== 'PAID' && invoice.status !== 'CANCELLED' && invoice.paidAmount === 0"
                  mat-stroked-button [routerLink]="['/invoices', invoice.id, 'edit']">
            <mat-icon>edit</mat-icon> Edit
          </button>
          <button *ngIf="auth.isAdmin() && invoice.status !== 'CANCELLED' && invoice.paidAmount === 0"
                  mat-stroked-button color="warn" (click)="cancelInvoice()">
            <mat-icon>cancel</mat-icon> Cancel
          </button>
        </div>
      </div>

      <mat-progress-bar *ngIf="loading" mode="indeterminate" style="margin-bottom:16px;"></mat-progress-bar>

      <!-- PDF Preview Frame -->
      <div *ngIf="showPdf && pdfUrl" class="card-surface pdf-preview-box">
        <iframe [src]="pdfUrl" title="PDF Invoice Preview" class="pdf-iframe"></iframe>
      </div>

      <!-- Invoice Document Card -->
      <ng-container *ngIf="invoice && !showPdf">
        <div class="card-surface doc-sheet">
          <div class="doc-header">
            <div>
              <div class="doc-company">{{ invoice.sellerName || invoice.businessName }}</div>
              <div class="doc-meta">
                <ng-container *ngIf="invoice.sellerAddress">
                  {{ invoice.sellerAddress }}, {{ invoice.sellerCity }}, {{ invoice.sellerState }} {{ invoice.sellerPincode }}<br />
                </ng-container>
                <span *ngIf="invoice.sellerPhone">Phone: {{ invoice.sellerPhone }}</span>
                <span *ngIf="invoice.sellerEmail"> {{ invoice.sellerPhone ? '• ' : '' }}{{ invoice.sellerEmail }}</span><br *ngIf="invoice.sellerPhone || invoice.sellerEmail" />
                <strong *ngIf="invoice.sellerGstin">GSTIN: {{ invoice.sellerGstin }}</strong>
              </div>
            </div>
            <div class="text-right">
              <div class="doc-title">TAX INVOICE</div>
              <div class="doc-number">{{ invoice.invoiceNumber }}</div>
              <div style="margin-top:8px;">
                <span class="status-badge" [ngClass]="'status-' + invoice.status.toLowerCase()">
                  {{ invoice.status.replace('_', ' ') }}
                </span>
              </div>
            </div>
          </div>

          <div class="doc-info-grid">
            <div class="info-box">
              <div class="box-label">Bill To</div>
              <div class="fw-700" style="font-size:15px;margin-bottom:4px;">{{ invoice.customerName }}</div>
              <div>{{ invoice.customerAddress }}</div>
              <div>{{ invoice.customerCity }}, {{ invoice.customerState }} {{ invoice.customerPincode }}</div>
              <div>Mobile: {{ invoice.customerMobile }}</div>
              <div *ngIf="invoice.customerEmail">Email: {{ invoice.customerEmail }}</div>
              <div *ngIf="invoice.customerGstin" class="fw-600" style="margin-top:4px;">GSTIN: {{ invoice.customerGstin }}</div>
            </div>
            <div class="info-box meta-bg">
              <div class="meta-line"><span>Invoice Date</span><strong>{{ invoice.invoiceDate | date:'dd MMM yyyy' }}</strong></div>
              <div class="meta-line"><span>Due Date</span><strong>{{ invoice.dueDate | date:'dd MMM yyyy' }}</strong></div>
              <div class="meta-line"><span>Seller State</span><strong>{{ invoice.sellerState }}</strong></div>
              <div class="meta-line"><span>Place of Supply</span><strong>{{ invoice.placeOfSupply }}</strong></div>
              <div class="meta-line">
                <span>GST Type</span>
                <span class="gst-pill" [ngClass]="invoice.gstType === 'INTRA_STATE' ? 'intra' : 'inter'">
                  {{ invoice.gstType === 'INTRA_STATE' ? 'Intra-State (CGST+SGST)' : 'Inter-State (IGST)' }}
                </span>
              </div>
            </div>
          </div>

          <div class="table-responsive" style="margin-top:20px;">
            <table class="doc-table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Item Description</th>
                  <th>HSN/SAC</th>
                  <th class="text-right">Qty</th>
                  <th class="text-right">Rate</th>
                  <th class="text-right">Disc.</th>
                  <th class="text-right">Taxable</th>
                  <ng-container *ngIf="invoice.gstType === 'INTRA_STATE'; else igstHead">
                    <th class="text-right">CGST</th>
                    <th class="text-right">SGST</th>
                  </ng-container>
                  <ng-template #igstHead><th class="text-right">IGST</th></ng-template>
                  <th class="text-right">Total</th>
                </tr>
              </thead>
              <tbody>
                <tr *ngFor="let item of invoice.items; let idx = index">
                  <td>{{ idx + 1 }}</td>
                  <td>
                    <div class="fw-600">{{ item.productName }}</div>
                    <div class="text-muted" style="font-size:11.5px;" *ngIf="item.productCode">{{ item.productCode }}</div>
                  </td>
                  <td>{{ item.hsnSacCode || '-' }}</td>
                  <td class="text-right tabular-nums">{{ item.quantity }}</td>
                  <td class="text-right tabular-nums">{{ item.unitPrice | inr }}</td>
                  <td class="text-right tabular-nums">{{ item.discountPercent > 0 ? (item.discountPercent + '%') : '-' }}</td>
                  <td class="text-right tabular-nums">{{ item.taxableAmount | inr }}</td>
                  <ng-container *ngIf="invoice.gstType === 'INTRA_STATE'; else igstCell">
                    <td class="text-right tabular-nums">{{ item.cgstAmount | inr }}<div class="text-muted" style="font-size:10.5px;">{{ item.cgstRate }}%</div></td>
                    <td class="text-right tabular-nums">{{ item.sgstAmount | inr }}<div class="text-muted" style="font-size:10.5px;">{{ item.sgstRate }}%</div></td>
                  </ng-container>
                  <ng-template #igstCell>
                    <td class="text-right tabular-nums">{{ item.igstAmount | inr }}<div class="text-muted" style="font-size:10.5px;">{{ item.igstRate }}%</div></td>
                  </ng-template>
                  <td class="text-right tabular-nums fw-600">{{ item.lineTotal | inr }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="doc-summary-grid">
            <div>
              <div class="box-label" *ngIf="invoice.notes">Notes</div>
              <p class="text-muted" style="font-size:13px;margin:4px 0 16px;">{{ invoice.notes }}</p>
              <div class="info-box" *ngIf="invoice.sellerBankName || invoice.sellerBankAccountNo">
                <div class="box-label">Bank Details</div>
                <div *ngIf="invoice.sellerBankName">Bank: {{ invoice.sellerBankName }}</div>
                <div *ngIf="invoice.sellerBankBranch">Branch: {{ invoice.sellerBankBranch }}</div>
                <div *ngIf="invoice.sellerBankAccountNo">A/C: {{ invoice.sellerBankAccountNo }}</div>
                <div *ngIf="invoice.sellerBankIfsc">IFSC: {{ invoice.sellerBankIfsc }}</div>
              </div>
            </div>
            <div class="totals-box">
              <div class="t-row"><span>Subtotal</span><span class="tabular-nums">{{ invoice.subtotal | inr }}</span></div>
              <div class="t-row"><span>Discount</span><span class="tabular-nums">- {{ invoice.totalDiscount | inr }}</span></div>
              <div class="t-row bg"><strong>Taxable Value</strong><strong class="tabular-nums">{{ invoice.taxableAmount | inr }}</strong></div>
              <ng-container *ngIf="invoice.gstType === 'INTRA_STATE'; else totalIgst">
                <div class="t-row"><span>CGST</span><span class="tabular-nums">{{ invoice.cgstAmount | inr }}</span></div>
                <div class="t-row"><span>SGST</span><span class="tabular-nums">{{ invoice.sgstAmount | inr }}</span></div>
              </ng-container>
              <ng-template #totalIgst>
                <div class="t-row"><span>IGST</span><span class="tabular-nums">{{ invoice.igstAmount | inr }}</span></div>
              </ng-template>
              <div class="t-row bg"><strong>Total GST</strong><strong class="tabular-nums">{{ invoice.totalTax | inr }}</strong></div>
              <div class="t-row grand"><span>GRAND TOTAL</span><span class="tabular-nums">{{ invoice.grandTotal | inr }}</span></div>
              <div class="t-row"><span>Amount Paid</span><strong class="tabular-nums" style="color:#15803d;">{{ invoice.paidAmount | inr }}</strong></div>
              <div class="t-row bg">
                <strong>Balance Due</strong>
                <strong class="tabular-nums" [style.color]="invoice.balanceAmount > 0 ? '#b91c1c' : '#15803d'">
                  {{ invoice.balanceAmount | inr }}
                </strong>
              </div>
            </div>
          </div>
        </div>

        <!-- Payment History -->
        <div class="card-surface no-print" style="margin-top:20px;padding:20px;">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;">
            <h3 style="margin:0;font-size:15px;font-weight:700;">Payment History ({{ invoice.payments.length }})</h3>
            <button *ngIf="canRecordPayment()" mat-stroked-button (click)="recordPayment()">
              <mat-icon>add</mat-icon> Record Payment
            </button>
          </div>
          <div *ngIf="invoice.payments.length > 0; else noPayments" class="table-responsive">
            <table class="doc-table">
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Method</th>
                  <th>Reference</th>
                  <th>Recorded By</th>
                  <th>Notes</th>
                  <th class="text-right">Amount</th>
                </tr>
              </thead>
              <tbody>
                <tr *ngFor="let p of invoice.payments">
                  <td>{{ p.paymentDate | date:'dd MMM yyyy' }}</td>
                  <td>{{ p.paymentMethod.replace('_', ' ') }}</td>
                  <td><code>{{ p.transactionReference || '-' }}</code></td>
                  <td>{{ p.recordedByName }}</td>
                  <td class="text-muted">{{ p.notes || '-' }}</td>
                  <td class="text-right tabular-nums fw-600" style="color:#15803d;">{{ p.amount | inr }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <ng-template #noPayments>
            <p class="text-muted" style="font-size:13px;margin:8px 0 0;">No payments have been recorded for this invoice yet.</p>
          </ng-template>
        </div>
      </ng-container>
    </div>
  `,
  styles: [`
    .action-group { display: flex; flex-wrap: wrap; gap: 8px; }
    .doc-sheet { padding: 32px; }
    .doc-header {
      display: flex;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 20px;
      padding-bottom: 20px;
      border-bottom: 2px solid var(--ims-border);
    }
    .doc-company { font-size: 20px; font-weight: 700; color: var(--ims-text); margin-bottom: 6px; }
    .doc-meta { font-size: 13px; color: var(--ims-text-muted); line-height: 1.5; }
    .doc-title { font-size: 22px; font-weight: 800; color: var(--ims-primary); letter-spacing: 0.04em; }
    .doc-number { font-size: 14px; font-weight: 600; color: #334155; }
    .doc-info-grid {
      display: grid;
      grid-template-columns: 1.2fr 0.8fr;
      gap: 16px;
      margin-top: 20px;
    }
    .info-box {
      border: 1px solid var(--ims-border);
      border-radius: 8px;
      padding: 14px 16px;
      font-size: 13px;
      line-height: 1.55;
      &.meta-bg { background: #f8fafc; }
    }
    .box-label {
      font-size: 11px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.06em;
      color: var(--ims-text-muted);
      margin-bottom: 6px;
    }
    .meta-line {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 3px 0;
      span:first-child { color: var(--ims-text-muted); }
    }
    .doc-table {
      width: 100%;
      border-collapse: collapse;
      font-size: 13px;
      th {
        background: #f8fafc;
        border: 1px solid var(--ims-border);
        padding: 10px;
        font-size: 11px;
        font-weight: 700;
        text-transform: uppercase;
        color: var(--ims-text-muted);
        text-align: left;
      }
      td {
        border: 1px solid var(--ims-border);
        padding: 10px;
        vertical-align: top;
      }
    }
    .doc-summary-grid {
      display: grid;
      grid-template-columns: 1.2fr 0.8fr;
      gap: 20px;
      margin-top: 20px;
    }
    .totals-box {
      border: 1px solid var(--ims-border);
      border-radius: 8px;
      overflow: hidden;
    }
    .t-row {
      display: flex;
      justify-content: space-between;
      padding: 9px 14px;
      font-size: 13.5px;
      border-bottom: 1px solid #f1f5f9;
      &.bg { background: #f8fafc; }
      &.grand { background: #0f172a; color: #ffffff; font-size: 16px; font-weight: 700; }
    }
    .pdf-preview-box { height: 78vh; }
    .pdf-iframe { width: 100%; height: 100%; border: none; }
    @media (max-width: 850px) {
      .doc-sheet { padding: 18px; }
      .doc-info-grid, .doc-summary-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class InvoiceDetailComponent implements OnInit, OnDestroy {
  invoice: InvoiceDetail | null = null;
  settings: BusinessSettings | null = null;
  loading = true;
  showPdf = false;
  pdfUrl: SafeResourceUrl | null = null;
  private rawBlobUrl: string | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private api: ApiService,
    public auth: AuthService,
    private notify: NotificationService,
    private dialog: MatDialog,
    private sanitizer: DomSanitizer
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.load(id);
  }

  ngOnDestroy(): void {
    if (this.rawBlobUrl) URL.revokeObjectURL(this.rawBlobUrl);
  }

  load(id: number): void {
    this.loading = true;
    this.api.getInvoice(id).subscribe({
      next: inv => {
        this.invoice = inv;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Invoice not found'));
        this.router.navigate(['/invoices']);
      }
    });
  }

  canRecordPayment(): boolean {
    return !!this.invoice
      && ['UNPAID', 'PARTIALLY_PAID', 'OVERDUE'].includes(this.invoice.status)
      && this.invoice.balanceAmount > 0;
  }

  togglePdfPreview(): void {
    if (!this.invoice) return;
    if (this.showPdf) {
      this.showPdf = false;
      return;
    }
    this.loading = true;
    this.api.downloadInvoicePdf(this.invoice.id, true).subscribe({
      next: blob => {
        if (this.rawBlobUrl) URL.revokeObjectURL(this.rawBlobUrl);
        this.rawBlobUrl = URL.createObjectURL(blob);
        this.pdfUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.rawBlobUrl);
        this.showPdf = true;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.notify.error('Failed to load PDF preview');
      }
    });
  }

  downloadPdf(): void {
    if (!this.invoice) return;
    this.api.downloadInvoicePdf(this.invoice.id, false).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `${this.invoice!.invoiceNumber}.pdf`;
        a.click();
        URL.revokeObjectURL(url);
      },
      error: () => this.notify.error('Failed to download PDF')
    });
  }

  printPage(): void {
    window.print();
  }

  finalize(): void {
    if (!this.invoice) return;
    this.api.finalizeInvoice(this.invoice.id).subscribe({
      next: inv => {
        this.invoice = inv;
        this.notify.success(`Invoice ${inv.invoiceNumber} issued.`);
      },
      error: err => this.notify.error(this.notify.extractError(err))
    });
  }

  recordPayment(): void {
    if (!this.invoice) return;
    const ref = this.dialog.open(RecordPaymentDialogComponent, {
      width: '500px',
      data: {
        invoice: {
          id: this.invoice.id,
          invoiceNumber: this.invoice.invoiceNumber,
          customerName: this.invoice.customerName,
          grandTotal: this.invoice.grandTotal,
          paidAmount: this.invoice.paidAmount,
          balanceAmount: this.invoice.balanceAmount
        }
      }
    });
    ref.afterClosed().subscribe(saved => {
      if (saved && this.invoice) {
        this.rawBlobUrl = null;
        this.showPdf = false;
        this.load(this.invoice.id);
      }
    });
  }

  cancelInvoice(): void {
    if (!this.invoice) return;
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: 'Cancel Invoice',
        message: `Cancel invoice ${this.invoice.invoiceNumber}? Cancelled invoices are excluded from sales reports.`,
        confirmLabel: 'Cancel Invoice',
        danger: true
      }
    });
    ref.afterClosed().subscribe(ok => {
      if (!ok || !this.invoice) return;
      this.api.cancelInvoice(this.invoice.id).subscribe({
        next: inv => {
          this.invoice = inv;
          this.notify.success('Invoice cancelled.');
        },
        error: err => this.notify.error(this.notify.extractError(err))
      });
    });
  }
}
