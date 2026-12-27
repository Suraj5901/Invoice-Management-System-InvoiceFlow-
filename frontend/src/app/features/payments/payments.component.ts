import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatDialog } from '@angular/material/dialog';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { Payment } from '../../core/models/models';
import { RecordPaymentDialogComponent } from './record-payment-dialog.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';
import { InrPipe } from '../../shared/pipes/inr.pipe';

@Component({
  selector: 'app-payments',
  standalone: true,
  imports: [
    CommonModule, FormsModule, RouterModule, MatTableModule, MatPaginatorModule,
    MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule,
    MatProgressBarModule, MatTooltipModule, InrPipe
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Payments</h1>
          <p class="subtitle">Record partial or full payments and inspect transaction history</p>
        </div>
        <button mat-flat-button class="btn-primary" (click)="openRecordDialog()">
          <mat-icon>add</mat-icon> Record Payment
        </button>
      </div>

      <div class="card-surface">
        <div class="filter-bar">
          <mat-form-field appearance="outline" class="search-field">
            <mat-label>Search payments</mat-label>
            <mat-icon matPrefix style="margin-right:6px;color:#94a3b8;">search</mat-icon>
            <input matInput [(ngModel)]="search" (keyup.enter)="reload(0)" placeholder="Invoice #, customer, UTR/reference..." />
          </mat-form-field>
          <mat-form-field appearance="outline" style="width:155px;">
            <mat-label>From Date</mat-label>
            <input matInput type="date" [(ngModel)]="fromDate" (change)="reload(0)" />
          </mat-form-field>
          <mat-form-field appearance="outline" style="width:155px;">
            <mat-label>To Date</mat-label>
            <input matInput type="date" [(ngModel)]="toDate" (change)="reload(0)" />
          </mat-form-field>
          <button mat-stroked-button (click)="reload(0)">Filter</button>
        </div>

        <mat-progress-bar *ngIf="loading" mode="indeterminate"></mat-progress-bar>

        <div class="table-responsive" *ngIf="payments.length > 0; else empty">
          <table mat-table [dataSource]="payments">
            <ng-container matColumnDef="paymentDate">
              <th mat-header-cell *matHeaderCellDef>Date</th>
              <td mat-cell *matCellDef="let p">{{ p.paymentDate | date:'dd MMM yyyy' }}</td>
            </ng-container>
            <ng-container matColumnDef="invoiceNumber">
              <th mat-header-cell *matHeaderCellDef>Invoice #</th>
              <td mat-cell *matCellDef="let p">
                <a [routerLink]="['/invoices', p.invoiceId]" style="color:var(--ims-primary);font-weight:600;text-decoration:none;">
                  {{ p.invoiceNumber }}
                </a>
              </td>
            </ng-container>
            <ng-container matColumnDef="customerName">
              <th mat-header-cell *matHeaderCellDef>Customer</th>
              <td mat-cell *matCellDef="let p">{{ p.customerName }}</td>
            </ng-container>
            <ng-container matColumnDef="paymentMethod">
              <th mat-header-cell *matHeaderCellDef>Method</th>
              <td mat-cell *matCellDef="let p">
                <span class="gst-pill intra">{{ p.paymentMethod.replace('_', ' ') }}</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="reference">
              <th mat-header-cell *matHeaderCellDef>Reference</th>
              <td mat-cell *matCellDef="let p">
                <code *ngIf="p.transactionReference" style="font-size:12px;background:#f1f5f9;padding:2px 6px;border-radius:4px;">{{ p.transactionReference }}</code>
                <span *ngIf="!p.transactionReference" class="text-muted">—</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="recordedBy">
              <th mat-header-cell *matHeaderCellDef>Recorded By</th>
              <td mat-cell *matCellDef="let p" class="text-muted">{{ p.recordedByName }}</td>
            </ng-container>
            <ng-container matColumnDef="amount">
              <th mat-header-cell *matHeaderCellDef class="text-right">Amount</th>
              <td mat-cell *matCellDef="let p" class="text-right tabular-nums fw-700" style="color:#15803d;">
                {{ p.amount | inr }}
              </td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Actions</th>
              <td mat-cell *matCellDef="let p" class="text-right">
                <button mat-icon-button color="warn" matTooltip="Delete Payment" (click)="confirmDelete(p)">
                  <mat-icon>delete_outline</mat-icon>
                </button>
              </td>
            </ng-container>

            <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
            <tr mat-row *matRowDef="let row; columns: displayedColumns;"></tr>
          </table>
        </div>

        <ng-template #empty>
          <div class="empty-state" *ngIf="!loading">
            <mat-icon>payments</mat-icon>
            <h3>No payments found</h3>
            <p>Record a payment against any issued invoice.</p>
          </div>
        </ng-template>

        <mat-paginator [length]="total"
                       [pageIndex]="page"
                       [pageSize]="size"
                       [pageSizeOptions]="[10, 25, 50]"
                       (page)="onPage($event)">
        </mat-paginator>
      </div>
    </div>
  `
})
export class PaymentsComponent implements OnInit {
  payments: Payment[] = [];
  loading = false;
  search = '';
  fromDate = '';
  toDate = '';
  page = 0;
  size = 10;
  total = 0;
  displayedColumns: string[];

  constructor(
    private api: ApiService,
    public auth: AuthService,
    private notify: NotificationService,
    private dialog: MatDialog
  ) {
    const base = ['paymentDate', 'invoiceNumber', 'customerName', 'paymentMethod', 'reference', 'recordedBy', 'amount'];
    this.displayedColumns = this.auth.isAdmin() ? [...base, 'actions'] : base;
  }

  ngOnInit(): void {
    this.reload(0);
  }

  reload(page: number): void {
    this.page = page;
    this.loading = true;
    this.api.getPayments({
      search: this.search.trim(),
      fromDate: this.fromDate || undefined,
      toDate: this.toDate || undefined,
      page: this.page,
      size: this.size
    }).subscribe({
      next: res => {
        this.payments = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load payments'));
      }
    });
  }

  onPage(e: PageEvent): void {
    this.size = e.pageSize;
    this.reload(e.pageIndex);
  }

  openRecordDialog(): void {
    this.api.getInvoices({ page: 0, size: 100 }).subscribe({
      next: res => {
        const openInvoices = res.content.filter(i =>
          ['UNPAID', 'PARTIALLY_PAID', 'OVERDUE'].includes(i.status) && i.balanceAmount > 0
        );
        if (openInvoices.length === 0) {
          this.notify.error('No open invoices with pending balance found.');
          return;
        }
        const ref = this.dialog.open(RecordPaymentDialogComponent, {
          width: '520px',
          data: { openInvoices }
        });
        ref.afterClosed().subscribe(saved => {
          if (saved) this.reload(0);
        });
      },
      error: () => this.notify.error('Failed to load open invoices')
    });
  }

  confirmDelete(p: Payment): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: 'Delete Payment',
        message: `Remove payment of ₹${p.amount} for ${p.invoiceNumber}? The invoice balance and status will automatically recalculate.`,
        confirmLabel: 'Delete',
        danger: true
      }
    });
    ref.afterClosed().subscribe(ok => {
      if (!ok) return;
      this.api.deletePayment(p.id).subscribe({
        next: () => {
          this.notify.success('Payment removed and invoice updated.');
          this.reload(this.page);
        },
        error: err => this.notify.error(this.notify.extractError(err))
      });
    });
  }
}
