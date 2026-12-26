import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ApiService } from '../../core/services/api.service';
import { NotificationService } from '../../core/services/notification.service';
import { SalesReport } from '../../core/models/models';
import { InrPipe } from '../../shared/pipes/inr.pipe';

@Component({
  selector: 'app-sales-report',
  standalone: true,
  imports: [
    CommonModule, FormsModule, MatFormFieldModule, MatInputModule,
    MatSelectModule, MatButtonModule, MatIconModule, MatTableModule,
    MatProgressBarModule, InrPipe
  ],
  template: `
    <div class="page-container">
      <div class="page-header no-print">
        <div>
          <h1>Sales &amp; GST Report</h1>
          <p class="subtitle">Daily, monthly, yearly, and custom date range sales summary with GST breakdown</p>
        </div>
        <button mat-stroked-button (click)="printReport()">
          <mat-icon>print</mat-icon> Print Report
        </button>
      </div>

      <div class="card-surface no-print" style="margin-bottom:20px;">
        <div class="filter-bar" style="border-bottom:none;">
          <mat-form-field appearance="outline" style="width:170px;">
            <mat-label>Group By</mat-label>
            <mat-select [(ngModel)]="groupBy" (selectionChange)="load()">
              <mat-option value="DAILY">Daily</mat-option>
              <mat-option value="MONTHLY">Monthly</mat-option>
              <mat-option value="YEARLY">Yearly</mat-option>
            </mat-select>
          </mat-form-field>
          <mat-form-field appearance="outline" style="width:170px;">
            <mat-label>From Date</mat-label>
            <input matInput type="date" [(ngModel)]="fromDate" />
          </mat-form-field>
          <mat-form-field appearance="outline" style="width:170px;">
            <mat-label>To Date</mat-label>
            <input matInput type="date" [(ngModel)]="toDate" />
          </mat-form-field>
          <button mat-flat-button class="btn-primary" (click)="load()">Apply Filter</button>
          <button mat-button (click)="reset()">Reset</button>
        </div>
      </div>

      <mat-progress-bar *ngIf="loading" mode="indeterminate" style="margin-bottom:16px;"></mat-progress-bar>

      <ng-container *ngIf="report">
        <div class="summary-strip">
          <div class="sum-card"><span>Invoices</span><strong class="tabular-nums">{{ report.totalInvoices }}</strong></div>
          <div class="sum-card"><span>Taxable Value</span><strong class="tabular-nums">{{ report.totalTaxableAmount | inr }}</strong></div>
          <div class="sum-card"><span>CGST + SGST</span><strong class="tabular-nums">{{ (report.totalCgst + report.totalSgst) | inr }}</strong></div>
          <div class="sum-card"><span>IGST</span><strong class="tabular-nums">{{ report.totalIgst | inr }}</strong></div>
          <div class="sum-card accent"><span>Gross Sales</span><strong class="tabular-nums">{{ report.grandTotalSales | inr }}</strong></div>
          <div class="sum-card green"><span>Collected</span><strong class="tabular-nums">{{ report.totalCollected | inr }}</strong></div>
        </div>

        <div class="card-surface" style="margin-top:20px;">
          <div class="table-responsive" *ngIf="report.rows.length > 0; else empty">
            <table mat-table [dataSource]="report.rows">
              <ng-container matColumnDef="period">
                <th mat-header-cell *matHeaderCellDef>Period</th>
                <td mat-cell *matCellDef="let r" class="fw-600">{{ r.period }}</td>
              </ng-container>
              <ng-container matColumnDef="invoiceCount">
                <th mat-header-cell *matHeaderCellDef class="text-right">Invoices</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums">{{ r.invoiceCount }}</td>
              </ng-container>
              <ng-container matColumnDef="taxableAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">Taxable</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums">{{ r.taxableAmount | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="cgstAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">CGST</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums">{{ r.cgstAmount | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="sgstAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">SGST</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums">{{ r.sgstAmount | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="igstAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">IGST</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums">{{ r.igstAmount | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="grandTotal">
                <th mat-header-cell *matHeaderCellDef class="text-right">Gross Total</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums fw-700">{{ r.grandTotal | inr }}</td>
              </ng-container>
              <ng-container matColumnDef="paidAmount">
                <th mat-header-cell *matHeaderCellDef class="text-right">Collected</th>
                <td mat-cell *matCellDef="let r" class="text-right tabular-nums" style="color:#15803d;">{{ r.paidAmount | inr }}</td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="columns"></tr>
              <tr mat-row *matRowDef="let row; columns: columns;"></tr>
            </table>
          </div>
          <ng-template #empty>
            <div class="empty-state">
              <mat-icon>bar_chart</mat-icon>
              <h3>No sales data for selected range</h3>
              <p>Draft and cancelled invoices are excluded from sales reports.</p>
            </div>
          </ng-template>
        </div>
      </ng-container>
    </div>
  `,
  styles: [`
    .summary-strip {
      display: grid;
      grid-template-columns: repeat(6, minmax(0, 1fr));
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
      &.accent { background: #eef2ff; border-color: #c7d2fe; strong { color: #3730a3; } }
      &.green { background: #dcfce7; border-color: #bbf7d0; strong { color: #15803d; } }
    }
    @media (max-width: 1100px) {
      .summary-strip { grid-template-columns: repeat(3, 1fr); }
    }
    @media (max-width: 600px) {
      .summary-strip { grid-template-columns: 1fr 1fr; }
    }
  `]
})
export class SalesReportComponent implements OnInit {
  groupBy = 'MONTHLY';
  fromDate = '';
  toDate = '';
  loading = false;
  report: SalesReport | null = null;
  columns = ['period', 'invoiceCount', 'taxableAmount', 'cgstAmount', 'sgstAmount', 'igstAmount', 'grandTotal', 'paidAmount'];

  constructor(private api: ApiService, private notify: NotificationService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.api.getSalesReport(this.groupBy, this.fromDate || undefined, this.toDate || undefined).subscribe({
      next: res => {
        this.report = res;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load sales report'));
      }
    });
  }

  reset(): void {
    this.groupBy = 'MONTHLY';
    this.fromDate = '';
    this.toDate = '';
    this.load();
  }

  printReport(): void {
    window.print();
  }
}
