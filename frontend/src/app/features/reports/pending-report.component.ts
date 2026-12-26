import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { PendingPaymentReport } from '../../core/models/models';
import { InrPipe } from '../../shared/pipes/inr.pipe';

@Component({
  selector: 'app-pending-report',
  standalone: true,
  imports: [CommonModule, RouterModule, MatTableModule, MatButtonModule, MatIconModule, MatProgressBarModule, InrPipe],
  template: `
    <div class="page-container">
      <div class="page-header no-print">
        <div>
          <h1>Pending Payment Report</h1>
          <p class="subtitle">Track unpaid, partially paid, and overdue customer receivables</p>
        </div>
        <button mat-stroked-button (click)="printReport()">
          <mat-icon>print</mat-icon> Print Report
        </button>
      </div>

      <mat-progress-bar *ngIf="loading" mode="indeterminate" style="margin-bottom:16px;"></mat-progress-bar>

      <ng-container *ngIf="report">
        <div class="summary-strip">
          <div class="sum-card"><span>Pending Invoices</span><strong class="tabular-nums">{{ report.totalPendingInvoices }}</strong></div>
          <div class="sum-card danger"><span>Overdue Count</span><strong class="tabular-nums">{{ report.overdueCount }}</strong></div>
          <div class="sum-card"><span>Invoice Value</span><strong class="tabular-nums">{{ report.totalInvoiceAmount | inr }}</strong></div>
          <div class="sum-card green"><span>Paid So Far</span><strong class="tabular-nums">{{ report.totalPaidAmount | inr }}</strong></div>
          <div class="sum-card amber"><span>Outstanding Balance</span><strong class="tabular-nums">{{ report.totalOutstandingAmount | inr }}</strong></div>
        </div>

        <div class="card-surface" style="margin-top:20px;">
          <div class="table-responsive" *ngIf="report.items.length > 0; else empty">
            <table mat-table [dataSource]="report.items">
              <ng-container matColumnDef="invoiceNumber">
                <th mat-header-cell *matHeaderCellDef>Invoice #</th>
                <td mat-cell *matCellDef="let r">
                  <a [routerLink]="['/invoices', r.invoiceId]" style="color:var(--ims-primary);font-weight:600;text-decoration:none;">
                    {{ r.invoiceNumber }}
                  </a>
                </td>
              </ng-container>
              <ng-container matColumnDef="customer">
                <th mat-header-cell *matHeaderCellDef>Customer</th>
                <td mat-cell *matCellDef="let r">
                  <div class="fw-600">{{ r.customerName }}</div>
                  <div class="text-muted" style="font-size:12px;">{{ r.customerMobile }}</div>
                </td>
              </ng-container>
              <ng-container matColumnDef="dueDate">
                <th mat-header-cell *matHeaderCellDef>Due Date</th>
                <td mat-cell *matCellDef="let r">{{ r.dueDate | date:'dd MMM yyyy' }}</td>
              </ng-container>
              <ng-container matColumnDef="status">
                <th mat-header-cell *matHeaderCellDef>Status</th>
                <td mat-cell *matCellDef="let r">
                  <span class="status-badge" [ngClass]="r.overdue ? 'status-overdue' : 'status-' + r.status.toLowerCase()">
                    {{ r.overdue ? ('OVERDUE ' + r.daysOverdue + 'd') : r.status.replace('_', ' ') }}
                  </span>
                </td>
              </ng-container>
              <ng-container matColumnDef="grandTotal">
                <th mat-header-cell *matHeaderCellDef class="text-right">Invoice Amt</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums">{{ r.grandTotal | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="paidAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">Paid</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums" style="color:#15803d;">{{ r.paidAmount | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="balanceAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">Outstanding</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums fw-700" style="color:#b91c1c;">{{ r.balanceAmount | inr }}</td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="columns"></tr>
              <tr mat-row *matRowDef="let row; columns: columns;"></tr>
            </table>
          </div>
          <ng-template #empty>
            <div class="empty-state">
              <mat-icon style="color:#15803d;">task_alt</mat-icon>
              <h3>All invoices are settled!</h3>
              <p>There are no pending or overdue payments right now.</p>
            </div>
          </ng-template>
        </div>
      </ng-container>
    </div>
  `,
  styles: [`
    .summary-strip {
      display: grid;
      grid-template-columns: repeat(5, minmax(0, 1fr));
      gap: 12px;
    }
    .sum-card {
      background: #fff;
      border: 1px solid var(--ims-border);
      border-radius: 10px;
      padding: 14px 16px;
      display: flex;
      flex-direction: column;
      gap: 4px;
      span { font-size: 11px; font-weight: 600; text-transform: uppercase; color: var(--ims-text-muted); }
      strong { font-size: 17px; color: var(--ims-text); }
      &.danger { background: #fee2e2; border-color: #fecaca; strong { color: #b91c1c; } }
      &.amber { background: #fef3c7; border-color: #fde68a; strong { color: #b45309; } }
      &.green { background: #dcfce7; border-color: #bbf7d0; strong { color: #15803d; } }
    }
    @media (max-width: 1000px) { .summary-strip { grid-template-columns: repeat(2, 1fr); } }
  `]
})
export class PendingReportComponent implements OnInit {
  loading = true;
  report: PendingPaymentReport | null = null;
  columns = ['invoiceNumber', 'customer', 'dueDate', 'status', 'grandTotal', 'paidAmount', 'balanceAmount'];

  constructor(private api: ApiService, private notify: NotificationService) {}

  ngOnInit(): void {
    this.api.getPendingPaymentReport().subscribe({
      next: res => {
        this.report = res;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load pending payments report'));
      }
    });
  }

  printReport(): void {
    window.print();
  }
}
