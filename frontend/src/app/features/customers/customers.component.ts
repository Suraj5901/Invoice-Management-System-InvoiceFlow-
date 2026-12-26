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
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import { Customer } from '../../core/models/models';
import { INDIAN_STATES } from '../../core/constants/indian-states';
import { CustomerDialogComponent } from './customer-dialog.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-customers',
  standalone: true,
  imports: [
    CommonModule, FormsModule, MatTableModule, MatPaginatorModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, MatProgressBarModule, MatTooltipModule
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Customers</h1>
          <p class="subtitle">Manage client contact details, billing state, and GSTIN</p>
        </div>
        <button mat-flat-button class="btn-primary" (click)="openDialog(null)">
          <mat-icon>person_add</mat-icon> Add Customer
        </button>
      </div>

      <div class="card-surface">
        <div class="filter-bar">
          <mat-form-field appearance="outline" class="search-field">
            <mat-label>Search customers</mat-label>
            <mat-icon matPrefix style="margin-right:6px;color:#94a3b8;">search</mat-icon>
            <input matInput [(ngModel)]="search" (keyup.enter)="reload(0)" placeholder="Name, email, mobile, city, GSTIN..." />
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:190px;">
            <mat-label>State</mat-label>
            <mat-select [(ngModel)]="stateFilter" (selectionChange)="reload(0)">
              <mat-option value="">All States</mat-option>
              <mat-option *ngFor="let s of states" [value]="s">{{ s }}</mat-option>
            </mat-select>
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

        <div class="table-responsive" *ngIf="customers.length > 0; else empty">
          <table mat-table [dataSource]="customers">
            <ng-container matColumnDef="name">
              <th mat-header-cell *matHeaderCellDef>Customer</th>
              <td mat-cell *matCellDef="let c">
                <div class="fw-600">{{ c.name }}</div>
                <div class="text-muted" style="font-size:12px;">{{ c.email || 'No email' }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="mobile">
              <th mat-header-cell *matHeaderCellDef>Mobile</th>
              <td mat-cell *matCellDef="let c" class="tabular-nums">{{ c.mobile }}</td>
            </ng-container>
            <ng-container matColumnDef="location">
              <th mat-header-cell *matHeaderCellDef>City / State</th>
              <td mat-cell *matCellDef="let c">
                {{ c.city }}, <span class="fw-600">{{ c.state }}</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="gstin">
              <th mat-header-cell *matHeaderCellDef>GSTIN</th>
              <td mat-cell *matCellDef="let c">
                <code *ngIf="c.gstin" style="font-size:12px;background:#f1f5f9;padding:2px 6px;border-radius:4px;">{{ c.gstin }}</code>
                <span *ngIf="!c.gstin" class="text-muted">Unregistered</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Status</th>
              <td mat-cell *matCellDef="let c">
                <span class="status-badge" [ngClass]="c.active ? 'status-active' : 'status-inactive'">
                  {{ c.active ? 'Active' : 'Inactive' }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Actions</th>
              <td mat-cell *matCellDef="let c" class="text-right" style="white-space:nowrap;">
                <button mat-icon-button matTooltip="Edit" (click)="openDialog(c)">
                  <mat-icon>edit</mat-icon>
                </button>
                <button *ngIf="auth.isAdmin()" mat-icon-button color="warn" matTooltip="Delete" (click)="confirmDelete(c)">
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
            <mat-icon>groups</mat-icon>
            <h3>No customers found</h3>
            <p>Add your first customer or adjust your search filters.</p>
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
export class CustomersComponent implements OnInit {
  states = INDIAN_STATES;
  customers: Customer[] = [];
  columns = ['name', 'mobile', 'location', 'gstin', 'status', 'actions'];
  loading = false;
  search = '';
  stateFilter = '';
  activeFilter: boolean | null = null;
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
    this.api.getCustomers({
      search: this.search.trim(),
      state: this.stateFilter,
      active: this.activeFilter,
      page: this.page,
      size: this.size
    }).subscribe({
      next: res => {
        this.customers = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load customers'));
      }
    });
  }

  onPage(e: PageEvent): void {
    this.size = e.pageSize;
    this.reload(e.pageIndex);
  }

  openDialog(customer: Customer | null): void {
    const ref = this.dialog.open(CustomerDialogComponent, {
      width: '620px',
      data: customer
    });
    ref.afterClosed().subscribe(saved => {
      if (saved) this.reload(this.page);
    });
  }

  confirmDelete(customer: Customer): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: 'Delete Customer',
        message: `Are you sure you want to delete "${customer.name}"? Customers with existing invoices cannot be deleted.`,
        confirmLabel: 'Delete',
        danger: true
      }
    });
    ref.afterClosed().subscribe(ok => {
      if (!ok) return;
      this.api.deleteCustomer(customer.id).subscribe({
        next: () => {
          this.notify.success('Customer deleted.');
          this.reload(this.page);
        },
        error: err => this.notify.error(this.notify.extractError(err, 'Cannot delete customer'))
      });
    });
  }
}
