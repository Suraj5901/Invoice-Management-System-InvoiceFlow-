import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatDialog } from '@angular/material/dialog';
import { ApiService } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { InvoiceStatus, InvoiceSummary } from '../../core/models/models';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';
import { InrPipe } from '../../shared/pipes/inr.pipe';

@Component({
  selector: 'app-invoices-list',
  standalone: true,
  imports: [
    CommonModule, FormsModule, RouterModule, MatTableModule, MatPaginatorModule,
    MatFormFieldModule, MatInputModule, MatSelectModule, MatButtonModule,
    MatIconModule, MatProgressBarModule, MatTooltipModule, InrPipe
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Invoices</h1>
          <p class="subtitle">Create, track, download PDF, and manage GST tax invoices</p>
        </div>
        <button mat-flat-button class="btn-primary" routerLink="/invoices/new">
          <mat-icon>add</mat-icon> Create Invoice
        </button>
      </div>

      <div class="card-surface">
        <div class="filter-bar">
          <mat-form-field appearance="outline" class="search-field">
            <mat-label>Search invoices</mat-label>
            <mat-icon matPrefix style="margin-right:6px;color:#94a3b8;">search</mat-icon>
            <input matInput [(ngModel)]="search" (keyup.enter)="reload(0)" placeholder="Invoice number or customer name..." />
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:165px;">
            <mat-label>Status</mat-label>
            <mat-select [(ngModel)]="statusFilter" (selectionChange)="reload(0)">
              <mat-option value="">All Statuses</mat-option>
              <mat-option value="DRAFT">Draft</mat-option>
              <mat-option value="UNPAID">Unpaid</mat-option>
              <mat-option value="PARTIALLY_PAID">Partially Paid</mat-option>
              <mat-option value="PAID">Paid</mat-option>
              <mat-option value="OVERDUE">Overdue</mat-option>
              <mat-option value="CANCELLED">Cancelled</mat-option>
            </mat-select>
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

        <div class="table-responsive" *ngIf="invoices.length > 0; else empty">
          <table mat-table [dataSource]="invoices">
            <ng-container matColumnDef="invoiceNumber">
              <th mat-header-cell *matHeaderCellDef>Invoice #</th>
              <td mat-cell *matCellDef="let row">
                <a [routerLink]="['/invoices', row.id]" style="color:var(--ims-primary);font-weight:600;text-decoration:none;">
                  {{ row.invoiceNumber }}
                </a>
              </td>
            </ng-container>
            <ng-container matColumnDef="customer">
              <th mat-header-cell *matHeaderCellDef>Customer</th>
              <td mat-cell *matCellDef="let row">
                <div class="fw-600">{{ row.customerName }}</div>
                <div class="text-muted" style="font-size:12px;">{{ row.customerState }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="dates">
              <th mat-header-cell *matHeaderCellDef>Date / Due</th>
              <td mat-cell *matCellDef="let row" style="font-size:12.5px;">
                <div>{{ row.invoiceDate | date:'dd MMM yyyy' }}</div>
                <div class="text-muted">Due {{ row.dueDate | date:'dd MMM yyyy' }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="gstType">
              <th mat-header-cell *matHeaderCellDef>GST</th>
              <td mat-cell *matCellDef="let row">
                <span class="gst-pill" [ngClass]="row.gstType === 'INTRA_STATE' ? 'intra' : 'inter'">
                  {{ row.gstType === 'INTRA_STATE' ? 'CGST+SGST' : 'IGST' }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="grandTotal">
              <th mat-header-cell *matHeaderCellDef class="text-right">Total</th>
              <td mat-cell *matCellDef="let row" class="text-right tabular-nums fw-600">{{ row.grandTotal | inr }}</td>
            </ng-container>
            <ng-container matColumnDef="balanceAmount">
              <th mat-header-cell *matHeaderCellDef class="text-right">Balance</th>
              <td mat-cell *matCellDef="let row" class="text-right tabular-nums"
                  [style.color]="row.balanceAmount > 0 ? '#b91c1c' : '#15803d'">
                {{ row.balanceAmount | inr }}
              </td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Status</th>
              <td mat-cell *matCellDef="let row">
                <span class="status-badge" [ngClass]="'status-' + row.status.toLowerCase()">
                  {{ row.status.replace('_', ' ') }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Actions</th>
              <td mat-cell *matCellDef="let row" class="text-right" style="white-space:nowrap;">
                <button mat-icon-button matTooltip="View Details" [routerLink]="['/invoices', row.id]">
                  <mat-icon>visibility</mat-icon>
                </button>
                <button mat-icon-button matTooltip="Download PDF" (click)="downloadPdf(row)">
                  <mat-icon>picture_as_pdf</mat-icon>
                </button>
                <button *ngIf="row.status !== 'PAID' && row.status !== 'CANCELLED' && row.paidAmount === 0"
                        mat-icon-button matTooltip="Edit" [routerLink]="['/invoices', row.id, 'edit']">
                  <mat-icon>edit</mat-icon>
                </button>
                <button *ngIf="auth.isAdmin() && row.status === 'DRAFT'"
                        mat-icon-button color="warn" matTooltip="Delete Draft" (click)="deleteDraft(row)">
                  <mat-icon>delete_outline</mat-icon>
                </button>
              </td>
            </ng-container>
            <tr mat-header-row *matHeaderRowDef="columns"></tr>
            <tr mat-row *matRowDef="let row; columns: columns;"></tr>
          </table>
        </div>

        <ng-template #empty>
          <div class="empty-state" *ngIf="!loading">
            <mat-icon>description</mat-icon>
            <h3>No invoices found</h3>
            <p>Create your first GST invoice to get started.</p>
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
export class InvoicesListComponent implements OnInit {
  invoices: InvoiceSummary[] = [];
  columns = ['invoiceNumber', 'customer', 'dates', 'gstType', 'grandTotal', 'balanceAmount', 'status', 'actions'];
  loading = false;
  search = '';
  statusFilter: InvoiceStatus | '' = '';
  fromDate = '';
  toDate = '';
  page = 0;
  size = 10;
  total = 0;

  constructor(
    private api: ApiService,
    public auth: AuthService,
    private notify: NotificationService,
    private dialog: MatDialog
  ) {}

  ngOnInit(): void {
    this.reload(0);
  }

  reload(page: number): void {
    this.page = page;
    this.loading = true;
    this.api.getInvoices({
      search: this.search.trim(),
      status: this.statusFilter,
      fromDate: this.fromDate || undefined,
      toDate: this.toDate || undefined,
      page: this.page,
      size: this.size
    }).subscribe({
      next: res => {
        this.invoices = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load invoices'));
      }
    });
  }

  onPage(e: PageEvent): void {
    this.size = e.pageSize;
    this.reload(e.pageIndex);
  }

  downloadPdf(row: InvoiceSummary): void {
    this.api.downloadInvoicePdf(row.id, false).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `${row.invoiceNumber}.pdf`;
        a.click();
        URL.revokeObjectURL(url);
      },
      error: () => this.notify.error('Failed to download PDF')
    });
  }

  deleteDraft(row: InvoiceSummary): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: {
        title: 'Delete Draft Invoice',
        message: `Delete draft ${row.invoiceNumber}? This action cannot be undone.`,
        confirmLabel: 'Delete',
        danger: true
      }
    });
    ref.afterClosed().subscribe(ok => {
      if (!ok) return;
      this.api.deleteDraftInvoice(row.id).subscribe({
        next: () => {
          this.notify.success('Draft invoice deleted.');
          this.reload(this.page);
        },
        error: err => this.notify.error(this.notify.extractError(err))
      });
    });
  }
}
