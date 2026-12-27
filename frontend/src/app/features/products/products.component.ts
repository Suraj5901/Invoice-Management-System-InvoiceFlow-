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
import { Product } from '../../core/models/models';
import { GST_RATES } from '../../core/constants/indian-states';
import { ProductDialogComponent } from './product-dialog.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';
import { InrPipe } from '../../shared/pipes/inr.pipe';

@Component({
  selector: 'app-products',
  standalone: true,
  imports: [
    CommonModule, FormsModule, MatTableModule, MatPaginatorModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, MatProgressBarModule,
    MatTooltipModule, InrPipe
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>Products &amp; Services</h1>
          <p class="subtitle">Catalog with HSN/SAC codes, pricing, and GST slabs</p>
        </div>
        <button *ngIf="auth.isAdmin()" mat-flat-button class="btn-primary" (click)="openDialog(null)">
          <mat-icon>add</mat-icon> Add Product
        </button>
        <span *ngIf="!auth.isAdmin()" class="status-badge status-unpaid">View Only (Staff)</span>
      </div>

      <div class="card-surface">
        <div class="filter-bar">
          <mat-form-field appearance="outline" class="search-field">
            <mat-label>Search products</mat-label>
            <mat-icon matPrefix style="margin-right:6px;color:#94a3b8;">search</mat-icon>
            <input matInput [(ngModel)]="search" (keyup.enter)="reload(0)" placeholder="Name, code, HSN/SAC..." />
          </mat-form-field>

          <mat-form-field appearance="outline" style="width:140px;">
            <mat-label>GST Rate</mat-label>
            <mat-select [(ngModel)]="gstFilter" (selectionChange)="reload(0)">
              <mat-option [value]="null">All Slabs</mat-option>
              <mat-option *ngFor="let r of gstRates" [value]="r">{{ r }}%</mat-option>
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

        <div class="table-responsive" *ngIf="products.length > 0; else empty">
          <table mat-table [dataSource]="products">
            <ng-container matColumnDef="productCode">
              <th mat-header-cell *matHeaderCellDef>Code</th>
              <td mat-cell *matCellDef="let p">
                <code style="font-size:12px;background:#f1f5f9;padding:2px 6px;border-radius:4px;">{{ p.productCode }}</code>
              </td>
            </ng-container>
            <ng-container matColumnDef="name">
              <th mat-header-cell *matHeaderCellDef>Product / Service</th>
              <td mat-cell *matCellDef="let p">
                <div class="fw-600">{{ p.name }}</div>
                <div class="text-muted" style="font-size:12px;">{{ p.description || '—' }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="hsn">
              <th mat-header-cell *matHeaderCellDef>HSN/SAC</th>
              <td mat-cell *matCellDef="let p">{{ p.hsnSacCode || '—' }}</td>
            </ng-container>
            <ng-container matColumnDef="unitPrice">
              <th mat-header-cell *matHeaderCellDef class="text-right">Unit Price</th>
              <td mat-cell *matCellDef="let p" class="text-right tabular-nums fw-600">
                {{ p.unitPrice | inr }} <span class="text-muted" style="font-weight:400;font-size:12px;">/ {{ p.unit }}</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="gstRate">
              <th mat-header-cell *matHeaderCellDef class="text-center">GST</th>
              <td mat-cell *matCellDef="let p" class="text-center">
                <span class="gst-pill intra">{{ p.gstRate }}%</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Status</th>
              <td mat-cell *matCellDef="let p">
                <span class="status-badge" [ngClass]="p.active ? 'status-active' : 'status-inactive'">
                  {{ p.active ? 'Active' : 'Inactive' }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Actions</th>
              <td mat-cell *matCellDef="let p" class="text-right" style="white-space:nowrap;">
                <button mat-icon-button matTooltip="Edit" (click)="openDialog(p)">
                  <mat-icon>edit</mat-icon>
                </button>
                <button mat-icon-button [matTooltip]="p.active ? 'Deactivate' : 'Activate'" (click)="toggleStatus(p)">
                  <mat-icon>{{ p.active ? 'toggle_on' : 'toggle_off' }}</mat-icon>
                </button>
                <button mat-icon-button color="warn" matTooltip="Delete" (click)="confirmDelete(p)">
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
            <mat-icon>inventory_2</mat-icon>
            <h3>No products found</h3>
            <p>Adjust your search filters or add products to the catalog.</p>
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
export class ProductsComponent implements OnInit {
  gstRates = GST_RATES;
  products: Product[] = [];
  loading = false;
  search = '';
  gstFilter: number | null = null;
  activeFilter: boolean | null = null;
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
    const base = ['productCode', 'name', 'hsn', 'unitPrice', 'gstRate', 'status'];
    this.displayedColumns = this.auth.isAdmin() ? [...base, 'actions'] : base;
  }

  ngOnInit(): void {
    this.reload(0);
  }

  reload(page: number): void {
    this.page = page;
    this.loading = true;
    this.api.getProducts({
      search: this.search.trim(),
      gstRate: this.gstFilter,
      active: this.activeFilter,
      page: this.page,
      size: this.size
    }).subscribe({
      next: res => {
        this.products = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load products'));
      }
    });
  }

  onPage(e: PageEvent): void {
    this.size = e.pageSize;
    this.reload(e.pageIndex);
  }

  openDialog(product: Product | null): void {
    const ref = this.dialog.open(ProductDialogComponent, {
      width: '620px',
      data: product
    });
    ref.afterClosed().subscribe(saved => {
      if (saved) this.reload(this.page);
    });
  }

  toggleStatus(p: Product): void {
    this.api.toggleProductStatus(p.id, !p.active).subscribe({
      next: () => {
        this.notify.success(`Product ${!p.active ? 'activated' : 'deactivated'}.`);
        this.reload(this.page);
      },
      error: err => this.notify.error(this.notify.extractError(err))
    });
  }

  confirmDelete(p: Product): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '420px',
      data: {
        title: 'Delete Product',
        message: `Delete "${p.name}" (${p.productCode})? Existing invoices keep their line-item snapshot.`,
        confirmLabel: 'Delete',
        danger: true
      }
    });
    ref.afterClosed().subscribe(ok => {
      if (!ok) return;
      this.api.deleteProduct(p.id).subscribe({
        next: () => {
          this.notify.success('Product deleted.');
          this.reload(this.page);
        },
        error: err => this.notify.error(this.notify.extractError(err))
      });
    });
  }
}
