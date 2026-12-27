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
import { Business, InvoiceStatus, InvoiceSummary } from '../../core/models/models';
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
          <h1>Invoice History</h1>
          <p class="subtitle">Search, filter by date preset / year / month / payment status, download &amp; print GST invoices</p>
        </div>
        <button *ngIf="!auth.isSuperAdmin()" mat-flat-button class="btn-primary" routerLink="/invoices/new">
          <mat-icon>add</mat-icon> Create Invoice
        </button>
      </div>

      <div class="card-surface">
        <!-- Quick Date Presets -->
        <div class="preset-bar">
          <button mat-stroked-button *ngFor="let p of presets"
                  [class.active-preset]="activePreset === p.key"
                  (click)="applyPreset(p.key)">{{ p.label }}</button>
          <button mat-button (click)="resetFilters()">Reset</button>
        </div>

        <div class="filter-bar">
          <mat-form-field appearance="outline" class="search-field">
            <mat-label>Search</mat-label>
            <mat-icon matPrefix style="margin-right:6px;color:#94a3b8;">search</mat-icon>
            <input matInput [(ngModel)]="search" (keyup.enter)="reload(0)" placeholder="Invoice #, customer name, or GSTIN..." />
          </mat-form-field>

          <mat-form-field *ngIf="auth.isSuperAdmin()" appearance="outline" style="width:190px;">
            <mat-label>Business</mat-label>
            <mat-select [(ngModel)]="businessFilter" (selectionChange)="reload(0)">
              <mat-option [value]="null">All Businesses</mat-option>
              <mat-option *ngFor="let b of businesses" [value]="b.id">{{ b.name }}</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:150px;">
            <mat-label>Invoice Status</mat-label>
            <mat-select [(ngModel)]="statusFilter" (selectionChange)="reload(0)">
              <mat-option value="">All</mat-option>
              <mat-option value="DRAFT">Draft</mat-option>
              <mat-option value="UNPAID">Unpaid</mat-option>
              <mat-option value="PARTIALLY_PAID">Partially Paid</mat-option>
              <mat-option value="PAID">Paid</mat-option>
              <mat-option value="OVERDUE">Overdue</mat-option>
              <mat-option value="CANCELLED">Cancelled</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:140px;">
            <mat-label>Payment</mat-label>
            <mat-select [(ngModel)]="paymentFilter" (selectionChange)="reload(0)">
              <mat-option value="">All</mat-option>
              <mat-option value="PAID">Paid</mat-option>
              <mat-option value="PARTIAL">Partial</mat-option>
              <mat-option value="UNPAID">Unpaid</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:145px;">
            <mat-label>From Date</mat-label>
            <input matInput type="date" [(ngModel)]="fromDate" (change)="activePreset='CUSTOM'; reload(0)" />
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:145px;">
            <mat-label>To Date</mat-label>
            <input matInput type="date" [(ngModel)]="toDate" (change)="activePreset='CUSTOM'; reload(0)" />
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:145px;">
            <mat-label>Sort By</mat-label>
            <mat-select [(ngModel)]="sortBy" (selectionChange)="reload(0)">
              <mat-option value="invoiceDate">Invoice Date</mat-option>
              <mat-option value="dueDate">Due Date</mat-option>
              <mat-option value="invoiceNumber">Invoice #</mat-option>
              <mat-option value="grandTotal">Amount</mat-option>
              <mat-option value="balanceAmount">Balance</mat-option>
            </mat-select>
          </mat-form-field>

          <button mat-icon-button matTooltip="Toggle Sort Direction" (click)="sortDir = sortDir === 'desc' ? 'asc' : 'desc'; reload(0)">
            <mat-icon>{{ sortDir === 'desc' ? 'arrow_downward' : 'arrow_upward' }}</mat-icon>
          </button>

          <button mat-flat-button class="btn-primary" (click)="reload(0)">Apply</button>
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
                <div class="text-muted" style="font-size:11px;">{{ row.businessName }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="customer">
              <th mat-header-cell *matHeaderCellDef>Customer</th>
              <td mat-cell *matCellDef="let row">
                <div class="fw-600">{{ row.customerName }}</div>
                <div class="text-muted" style="font-size:11.5px;">{{ row.customerGstin || row.customerState }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="dates">
              <th mat-header-cell *matHeaderCellDef>Date / Due</th>
              <td mat-cell *matCellDef="let row" style="font-size:12px;">
                <div>{{ row.invoiceDate | date:'dd MMM yyyy' }}</div>
                <div class="text-muted">Due {{ row.dueDate | date:'dd MMM yyyy' }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="grandTotal">
              <th mat-header-cell *matHeaderCellDef class="text-right">Total</th>
              <td mat-cell *matCellDef="let row" class="text-right tabular-nums fw-600">{{ row.grandTotal | inr }}</td>
            </ng-container>
            <ng-container matColumnDef="paidAmount">
              <th mat-header-cell *matHeaderCellDef class="text-right">Paid</th>
              <td mat-cell *matCellDef="let row" class="text-right tabular-nums" style="color:#15803d;">{{ row.paidAmount | inr }}</td>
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
            <ng-container matColumnDef="createdBy">
              <th mat-header-cell *matHeaderCellDef>Created By</th>
              <td mat-cell *matCellDef="let row" class="text-muted" style="font-size:12.5px;">{{ row.createdByName }}</td>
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
            <mat-icon>history</mat-icon>
            <h3>No invoices match these filters</h3>
            <p>Try resetting filters or create a new GST invoice.</p>
          </div>
        </ng-template>

        <mat-paginator [length]="total" [pageIndex]="page" [pageSize]="size" [pageSizeOptions]="[10, 25, 50]" (page)="onPage($event)">
        </mat-paginator>
      </div>
    </div>
  `,
  styles: [`
    .preset-bar {
      display: flex; flex-wrap: wrap; gap: 6px; padding: 12px 20px; border-bottom: 1px solid var(--ims-border); background: #fff;
      button { height: 30px; line-height: 30px; font-size: 12px; padding: 0 12px; border-radius: 999px; }
      .active-preset { background: #eef2ff; color: #3730a3; border-color: #6366f1; font-weight: 600; }
    }
  `]
})
export class InvoicesListComponent implements OnInit {
  invoices: InvoiceSummary[] = [];
  businesses: Business[] = [];
  columns = ['invoiceNumber', 'customer', 'dates', 'grandTotal', 'paidAmount', 'balanceAmount', 'status', 'createdBy', 'actions'];
  presets = [
    { key: 'ALL', label: 'All Time' },
    { key: 'TODAY', label: 'Today' },
    { key: 'YESTERDAY', label: 'Yesterday' },
    { key: 'WEEK', label: 'This Week' },
    { key: 'MONTH', label: 'This Month' },
    { key: 'LAST_MONTH', label: 'Last Month' },
    { key: 'YEAR', label: 'This Year' }
  ];
  activePreset = 'ALL';
  loading = false;
  search = '';
  businessFilter: number | null = null;
  statusFilter: InvoiceStatus | '' = '';
  paymentFilter = '';
  fromDate = '';
  toDate = '';
  sortBy = 'invoiceDate';
  sortDir = 'desc';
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
    if (this.auth.isSuperAdmin()) {
      this.api.getAllBusinesses().subscribe({ next: b => this.businesses = b });
    }
    this.reload(0);
  }

  private iso(d: Date): string {
    return d.toISOString().substring(0, 10);
  }

  applyPreset(key: string): void {
    this.activePreset = key;
    const now = new Date();
    switch (key) {
      case 'TODAY':
        this.fromDate = this.iso(now);
        this.toDate = this.iso(now);
        break;
      case 'YESTERDAY': {
        const y = new Date(now);
        y.setDate(now.getDate() - 1);
        this.fromDate = this.iso(y);
        this.toDate = this.iso(y);
        break;
      }
      case 'WEEK': {
        const start = new Date(now);
        start.setDate(now.getDate() - now.getDay());
        this.fromDate = this.iso(start);
        this.toDate = this.iso(now);
        break;
      }
      case 'MONTH': {
        const start = new Date(now.getFullYear(), now.getMonth(), 1);
        this.fromDate = this.iso(start);
        this.toDate = this.iso(now);
        break;
      }
      case 'LAST_MONTH': {
        const start = new Date(now.getFullYear(), now.getMonth() - 1, 1);
        const end = new Date(now.getFullYear(), now.getMonth(), 0);
        this.fromDate = this.iso(start);
        this.toDate = this.iso(end);
        break;
      }
      case 'YEAR': {
        this.fromDate = `${now.getFullYear()}-01-01`;
        this.toDate = `${now.getFullYear()}-12-31`;
        break;
      }
      default:
        this.fromDate = '';
        this.toDate = '';
    }
    this.reload(0);
  }

  resetFilters(): void {
    this.search = '';
    this.businessFilter = null;
    this.statusFilter = '';
    this.paymentFilter = '';
    this.fromDate = '';
    this.toDate = '';
    this.sortBy = 'invoiceDate';
    this.sortDir = 'desc';
    this.activePreset = 'ALL';
    this.reload(0);
  }

  reload(page: number): void {
    this.page = page;
    this.loading = true;
    this.api.getInvoices({
      businessId: this.businessFilter,
      search: this.search.trim(),
      status: this.statusFilter,
      paymentStatus: this.paymentFilter || undefined,
      fromDate: this.fromDate || undefined,
      toDate: this.toDate || undefined,
      page: this.page,
      size: this.size,
      sortBy: this.sortBy,
      sortDir: this.sortDir
    }).subscribe({
      next: res => {
        this.invoices = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load invoice history'));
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
      data: { title: 'Delete Draft Invoice', message: `Delete draft ${row.invoiceNumber}?`, confirmLabel: 'Delete', danger: true }
    });
    ref.afterClosed().subscribe(ok => {
      if (!ok) return;
      this.api.deleteDraftInvoice(row.id).subscribe({
        next: () => { this.notify.success('Draft deleted.'); this.reload(this.page); },
        error: err => this.notify.error(this.notify.extractError(err))
      });
    });
  }
}
