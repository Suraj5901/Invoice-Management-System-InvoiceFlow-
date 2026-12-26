import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatTableModule } from '@angular/material/table';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { DashboardData, MonthlySalesPoint } from '../../core/models/models';
import { InrPipe } from '../../shared/pipes/inr.pipe';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterModule, MatIconModule, MatButtonModule, MatTableModule, MatProgressBarModule, InrPipe],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Dashboard Overview</h1>
          <p class="subtitle">Real-time snapshot of sales, payments, and GST invoicing activity</p>
        </div>
        <div style="display:flex;gap:10px;">
          <button mat-stroked-button routerLink="/customers">
            <mat-icon>person_add</mat-icon> Customers
          </button>
          <button mat-flat-button class="btn-primary" routerLink="/invoices/new">
            <mat-icon>add</mat-icon> Create Invoice
          </button>
        </div>
      </div>

      <mat-progress-bar *ngIf="loading" mode="indeterminate" style="margin-bottom:16px;"></mat-progress-bar>

      <ng-container *ngIf="data">
        <!-- KPI Cards -->
        <div class="kpi-grid">
          <div class="kpi-card">
            <div class="kpi-icon indigo"><mat-icon>trending_up</mat-icon></div>
            <div>
              <div class="kpi-label">Total Sales</div>
              <div class="kpi-value tabular-nums">{{ data.totalSales | inr }}</div>
              <div class="kpi-meta">{{ data.totalInvoices }} total invoices</div>
            </div>
          </div>
          <div class="kpi-card">
            <div class="kpi-icon green"><mat-icon>account_balance_wallet</mat-icon></div>
            <div>
              <div class="kpi-label">Payments Received</div>
              <div class="kpi-value tabular-nums">{{ data.totalPaymentsReceived | inr }}</div>
              <div class="kpi-meta">{{ data.paidInvoices }} paid in full</div>
            </div>
          </div>
          <div class="kpi-card">
            <div class="kpi-icon amber"><mat-icon>pending_actions</mat-icon></div>
            <div>
              <div class="kpi-label">Pending Payments</div>
              <div class="kpi-value tabular-nums">{{ data.pendingPayments | inr }}</div>
              <div class="kpi-meta">{{ data.overdueInvoices }} overdue &bull; {{ data.unpaidInvoices }} open</div>
            </div>
          </div>
          <div class="kpi-card">
            <div class="kpi-icon slate"><mat-icon>groups</mat-icon></div>
            <div>
              <div class="kpi-label">Active Customers</div>
              <div class="kpi-value tabular-nums">{{ data.totalCustomers }}</div>
              <div class="kpi-meta">{{ data.draftInvoices }} draft invoices</div>
            </div>
          </div>
        </div>

        <!-- Chart + Invoice Status Summary -->
        <div class="analytics-grid">
          <div class="card-surface panel">
            <div class="panel-header">
              <div>
                <h3>Monthly Sales Summary</h3>
                <p>Last 6 months gross billed revenue (incl. GST)</p>
              </div>
            </div>
            <div class="bar-chart">
              <div *ngFor="let pt of data.monthlySales" class="bar-col">
                <div class="bar-value tabular-nums">{{ pt.totalSales > 0 ? (pt.totalSales | inr) : '₹0' }}</div>
                <div class="bar-track">
                  <div class="bar-fill"
                       [style.height.%]="barHeight(pt)"
                       [title]="pt.month + ': ' + pt.invoiceCount + ' invoice(s), GST ' + (pt.totalTax | inr)">
                  </div>
                </div>
                <div class="bar-label">{{ pt.month }}</div>
                <div class="bar-count">{{ pt.invoiceCount }} inv</div>
              </div>
            </div>
          </div>

          <div class="card-surface panel">
            <div class="panel-header">
              <div>
                <h3>Invoice Status Breakdown</h3>
                <p>Live distribution across all invoices</p>
              </div>
            </div>
            <div class="status-list">
              <div class="status-row">
                <span><span class="dot paid"></span>Paid</span>
                <strong class="tabular-nums">{{ data.paidInvoices }}</strong>
              </div>
              <div class="status-row">
                <span><span class="dot open"></span>Unpaid / Partially Paid</span>
                <strong class="tabular-nums">{{ data.unpaidInvoices }}</strong>
              </div>
              <div class="status-row">
                <span><span class="dot overdue"></span>Overdue</span>
                <strong class="tabular-nums">{{ data.overdueInvoices }}</strong>
              </div>
              <div class="status-row">
                <span><span class="dot draft"></span>Draft</span>
                <strong class="tabular-nums">{{ data.draftInvoices }}</strong>
              </div>
            </div>
            <div class="collection-box">
              <div class="collection-label">
                <span>Collection Efficiency</span>
                <strong class="tabular-nums">{{ collectionRate() }}%</strong>
              </div>
              <div class="progress-track">
                <div class="progress-fill" [style.width.%]="collectionRate()"></div>
              </div>
            </div>
          </div>
        </div>

        <!-- Recent Invoices -->
        <div class="card-surface" style="margin-top:20px;">
          <div class="panel-header" style="padding:18px 20px;border-bottom:1px solid var(--ims-border);">
            <div>
              <h3>Recent Invoices</h3>
              <p>Latest generated tax invoices</p>
            </div>
            <button mat-button color="primary" routerLink="/invoices">View All</button>
          </div>
          <div class="table-responsive">
            <table mat-table [dataSource]="data.recentInvoices">
              <ng-container matColumnDef="invoiceNumber">
                <th mat-header-cell *matHeaderCellDef>Invoice #</th>
                <td mat-cell *matCellDef="let row">
                  <a [routerLink]="['/invoices', row.id]" class="inv-link fw-600">{{ row.invoiceNumber }}</a>
                </td>
              </ng-container>
              <ng-container matColumnDef="customerName">
                <th mat-header-cell *matHeaderCellDef>Customer</th>
                <td mat-cell *matCellDef="let row">{{ row.customerName }}</td>
              </ng-container>
              <ng-container matColumnDef="invoiceDate">
                <th mat-header-cell *matHeaderCellDef>Date</th>
                <td mat-cell *matCellDef="let row">{{ row.invoiceDate | date:'dd MMM yyyy' }}</td>
              </ng-container>
              <ng-container matColumnDef="gstType">
                <th mat-header-cell *matHeaderCellDef>GST Type</th>
                <td mat-cell *matCellDef="let row">
                  <span class="gst-pill" [ngClass]="row.gstType === 'INTRA_STATE' ? 'intra' : 'inter'">
                    {{ row.gstType === 'INTRA_STATE' ? 'CGST+SGST' : 'IGST' }}
                  </span>
                </td>
              </ng-container>
              <ng-container matColumnDef="grandTotal">
                <th mat-header-cell *matHeaderCellDef class="text-right">Amount</th>
                <td mat-cell *matCellDef="let row" class="text-right tabular-nums fw-600">{{ row.grandTotal | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="balanceAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">Balance</th>
                <td mat-cell *matCellDef="let row" class="text-right tabular-nums">{{ row.balanceAmount | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="status">
                <th mat-header-cell *matHeaderCellDef>Status</th>
                <td mat-cell *matCellDef="let row">
                  <span class="status-badge" [ngClass]="'status-' + row.status.toLowerCase()">
                    {{ row.status.replace('_', ' ') }}
                  </span>
                </td>
              </ng-container>

              <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
              <tr mat-row *matRowDef="let row; columns: displayedColumns;"></tr>
            </table>
          </div>
        </div>
      </ng-container>
    </div>
  `,
  styles: [`
    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(4, minmax(0, 1fr));
      gap: 16px;
      margin-bottom: 20px;
    }
    .kpi-card {
      background: #fff;
      border: 1px solid var(--ims-border);
      border-radius: var(--ims-radius);
      box-shadow: var(--ims-shadow);
      padding: 20px;
      display: flex;
      gap: 14px;
      align-items: flex-start;
    }
    .kpi-icon {
      width: 44px;
      height: 44px;
      border-radius: 10px;
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
      &.indigo { background: #eef2ff; color: #4f46e5; }
      &.green { background: #dcfce7; color: #15803d; }
      &.amber { background: #fef3c7; color: #b45309; }
      &.slate { background: #f1f5f9; color: #334155; }
    }
    .kpi-label {
      font-size: 12px;
      font-weight: 600;
      color: var(--ims-text-muted);
      text-transform: uppercase;
      letter-spacing: 0.04em;
    }
    .kpi-value {
      font-size: 21px;
      font-weight: 700;
      color: var(--ims-text);
      margin: 4px 0 2px;
    }
    .kpi-meta {
      font-size: 12px;
      color: var(--ims-text-muted);
    }
    .analytics-grid {
      display: grid;
      grid-template-columns: 1.65fr 1fr;
      gap: 16px;
    }
    .panel { padding: 20px; }
    .panel-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 16px;
      h3 { margin: 0; font-size: 15px; font-weight: 700; }
      p { margin: 2px 0 0; font-size: 12px; color: var(--ims-text-muted); }
    }
    .bar-chart {
      display: grid;
      grid-template-columns: repeat(6, 1fr);
      gap: 10px;
      align-items: end;
      height: 220px;
      padding-top: 12px;
    }
    .bar-col {
      display: flex;
      flex-direction: column;
      align-items: center;
      height: 100%;
    }
    .bar-value {
      font-size: 10px;
      color: var(--ims-text-muted);
      margin-bottom: 6px;
      white-space: nowrap;
    }
    .bar-track {
      width: 100%;
      max-width: 48px;
      flex: 1;
      background: #f1f5f9;
      border-radius: 8px;
      display: flex;
      align-items: flex-end;
      overflow: hidden;
    }
    .bar-fill {
      width: 100%;
      min-height: 4px;
      background: linear-gradient(180deg, #6366f1 0%, #4f46e5 100%);
      border-radius: 8px 8px 0 0;
      transition: height 0.4s ease;
    }
    .bar-label {
      font-size: 11px;
      font-weight: 600;
      color: #334155;
      margin-top: 8px;
    }
    .bar-count {
      font-size: 10px;
      color: var(--ims-text-muted);
    }
    .status-list {
      display: flex;
      flex-direction: column;
      gap: 12px;
      margin-bottom: 20px;
    }
    .status-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 13.5px;
      padding: 8px 12px;
      background: #f8fafc;
      border-radius: 8px;
      span { display: flex; align-items: center; gap: 8px; }
    }
    .dot {
      width: 10px;
      height: 10px;
      border-radius: 50%;
      &.paid { background: #16a34a; }
      &.open { background: #2563eb; }
      &.overdue { background: #dc2626; }
      &.draft { background: #d97706; }
    }
    .collection-box {
      padding: 14px;
      border-radius: 10px;
      background: #eef2ff;
    }
    .collection-label {
      display: flex;
      justify-content: space-between;
      font-size: 12.5px;
      color: #3730a3;
      margin-bottom: 8px;
    }
    .progress-track {
      height: 8px;
      background: #c7d2fe;
      border-radius: 999px;
      overflow: hidden;
    }
    .progress-fill {
      height: 100%;
      background: #4f46e5;
      border-radius: 999px;
    }
    .inv-link {
      color: var(--ims-primary);
      text-decoration: none;
      &:hover { text-decoration: underline; }
    }
    @media (max-width: 1100px) {
      .kpi-grid { grid-template-columns: repeat(2, 1fr); }
      .analytics-grid { grid-template-columns: 1fr; }
    }
    @media (max-width: 600px) {
      .kpi-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class DashboardComponent implements OnInit {
  loading = true;
  data: DashboardData | null = null;
  displayedColumns = ['invoiceNumber', 'customerName', 'invoiceDate', 'gstType', 'grandTotal', 'balanceAmount', 'status'];

  constructor(private api: ApiService, private notify: NotificationService) {}

  ngOnInit(): void {
    this.api.getDashboard().subscribe({
      next: res => {
        this.data = res;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load dashboard'));
      }
    });
  }

  barHeight(pt: MonthlySalesPoint): number {
    if (!this.data) return 0;
    const max = Math.max(...this.data.monthlySales.map(m => m.totalSales), 1);
    return Math.round((pt.totalSales / max) * 100);
  }

  collectionRate(): number {
    if (!this.data || this.data.totalSales <= 0) return 0;
    return Math.min(100, Math.round((this.data.totalPaymentsReceived / this.data.totalSales) * 100));
  }
}
