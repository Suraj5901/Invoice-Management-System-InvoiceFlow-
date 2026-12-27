import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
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
import { NotificationService } from '../../core/services/notification.service';
import { Business } from '../../core/models/models';
import { BusinessDialogComponent } from './business-dialog.component';

@Component({
  selector: 'app-businesses',
  standalone: true,
  imports: [
    CommonModule, FormsModule, MatTableModule, MatPaginatorModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, MatProgressBarModule, MatTooltipModule
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Business Management</h1>
          <p class="subtitle">SUPER_ADMIN only — create, configure, and activate/deactivate independent tenant businesses</p>
        </div>
        <button mat-flat-button class="btn-primary" (click)="openDialog(null)">
          <mat-icon>add_business</mat-icon> Create Business
        </button>
      </div>

      <div class="card-surface">
        <div class="filter-bar">
          <mat-form-field appearance="outline" class="search-field">
            <mat-label>Search businesses</mat-label>
            <mat-icon matPrefix style="margin-right:6px;color:#94a3b8;">search</mat-icon>
            <input matInput [(ngModel)]="search" (keyup.enter)="reload(0)" placeholder="Name, GSTIN, city..." />
          </mat-form-field>
          <mat-form-field appearance="outline" style="width:140px;">
            <mat-label>Status</mat-label>
            <mat-select [(ngModel)]="activeFilter" (selectionChange)="reload(0)">
              <mat-option [value]="null">All</mat-option>
              <mat-option [value]="true">Active</mat-option>
              <mat-option [value]="false">Inactive</mat-option>
            </mat-select>
          </mat-form-field>
          <button mat-stroked-button (click)="reload(0)">Search</button>
        </div>

        <mat-progress-bar *ngIf="loading" mode="indeterminate"></mat-progress-bar>

        <div class="table-responsive">
          <table mat-table [dataSource]="businesses">
            <ng-container matColumnDef="name">
              <th mat-header-cell *matHeaderCellDef>Business</th>
              <td mat-cell *matCellDef="let b">
                <div class="fw-700">{{ b.name }}</div>
                <div class="text-muted" style="font-size:12px;">{{ b.city }}, {{ b.state }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="gstin">
              <th mat-header-cell *matHeaderCellDef>GSTIN</th>
              <td mat-cell *matCellDef="let b">
                <code *ngIf="b.gstin" style="font-size:12px;background:#f1f5f9;padding:2px 6px;border-radius:4px;">{{ b.gstin }}</code>
                <span *ngIf="!b.gstin" class="text-muted">—</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="template">
              <th mat-header-cell *matHeaderCellDef>Default Template</th>
              <td mat-cell *matCellDef="let b">
                <span class="gst-pill" [ngClass]="b.defaultInvoiceTemplate === 'AR_ENGINEERING_CLASSIC' ? 'inter' : 'intra'">
                  {{ b.defaultInvoiceTemplate === 'AR_ENGINEERING_CLASSIC' ? 'A.R. Classic' : 'Professional Blue' }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="prefix">
              <th mat-header-cell *matHeaderCellDef>Prefix</th>
              <td mat-cell *matCellDef="let b"><code>{{ b.invoicePrefix }}</code></td>
            </ng-container>
            <ng-container matColumnDef="stats">
              <th mat-header-cell *matHeaderCellDef class="text-right">Users / Invoices</th>
              <td mat-cell *matCellDef="let b" class="text-right tabular-nums">
                {{ b.userCount }} / {{ b.invoiceCount }}
              </td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Status</th>
              <td mat-cell *matCellDef="let b">
                <span class="status-badge" [ngClass]="b.active ? 'status-active' : 'status-inactive'">
                  {{ b.active ? 'Active' : 'Inactive' }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Actions</th>
              <td mat-cell *matCellDef="let b" class="text-right" style="white-space:nowrap;">
                <button mat-icon-button matTooltip="Edit Business" (click)="openDialog(b)">
                  <mat-icon>edit</mat-icon>
                </button>
                <button mat-icon-button [matTooltip]="b.active ? 'Deactivate' : 'Activate'" (click)="toggle(b)">
                  <mat-icon>{{ b.active ? 'toggle_on' : 'toggle_off' }}</mat-icon>
                </button>
              </td>
            </ng-container>

            <tr mat-header-row *matHeaderRowDef="columns"></tr>
            <tr mat-row *matRowDef="let row; columns: columns;"></tr>
          </table>
        </div>

        <mat-paginator [length]="total" [pageIndex]="page" [pageSize]="size" (page)="onPage($event)"></mat-paginator>
      </div>
    </div>
  `
})
export class BusinessesComponent implements OnInit {
  businesses: Business[] = [];
  columns = ['name', 'gstin', 'template', 'prefix', 'stats', 'status', 'actions'];
  loading = false;
  search = '';
  activeFilter: boolean | null = null;
  page = 0;
  size = 10;
  total = 0;

  constructor(private api: ApiService, private notify: NotificationService, private dialog: MatDialog) {}

  ngOnInit(): void {
    this.reload(0);
  }

  reload(page: number): void {
    this.page = page;
    this.loading = true;
    this.api.getBusinesses({ search: this.search.trim(), active: this.activeFilter, page: this.page, size: this.size }).subscribe({
      next: res => {
        this.businesses = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load businesses'));
      }
    });
  }

  onPage(e: PageEvent): void {
    this.size = e.pageSize;
    this.reload(e.pageIndex);
  }

  openDialog(business: Business | null): void {
    const ref = this.dialog.open(BusinessDialogComponent, { width: '720px', data: business });
    ref.afterClosed().subscribe(saved => {
      if (saved) this.reload(this.page);
    });
  }

  toggle(b: Business): void {
    this.api.toggleBusinessStatus(b.id, !b.active).subscribe({
      next: () => {
        this.notify.success(`Business ${!b.active ? 'activated' : 'deactivated'}.`);
        this.reload(this.page);
      },
      error: err => this.notify.error(this.notify.extractError(err))
    });
  }
}
