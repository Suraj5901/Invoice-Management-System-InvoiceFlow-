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
import { Business, User } from '../../core/models/models';
import { UserDialogComponent } from './user-dialog.component';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-users',
  standalone: true,
  imports: [
    CommonModule, FormsModule, MatTableModule, MatPaginatorModule, MatFormFieldModule,
    MatInputModule, MatSelectModule, MatButtonModule, MatIconModule, MatProgressBarModule, MatTooltipModule
  ],
  template: `
    <div class="page-container">
      <div class="page-header">
        <div>
          <h1>User Management</h1>
          <p class="subtitle">{{ auth.isSuperAdmin() ? 'Manage platform admins, business admins, and staff accounts' : 'Manage staff accounts for ' + auth.businessName() }}</p>
        </div>
        <button mat-flat-button class="btn-primary" (click)="openDialog(null)">
          <mat-icon>person_add</mat-icon> Add User
        </button>
      </div>

      <div class="card-surface">
        <div class="filter-bar">
          <mat-form-field appearance="outline" class="search-field">
            <mat-label>Search users</mat-label>
            <mat-icon matPrefix style="margin-right:6px;color:#94a3b8;">search</mat-icon>
            <input matInput [(ngModel)]="search" (keyup.enter)="reload(0)" placeholder="Username, full name, or email..." />
          </mat-form-field>
          <mat-form-field *ngIf="auth.isSuperAdmin()" appearance="outline" style="width:220px;">
            <mat-label>Business</mat-label>
            <mat-select [(ngModel)]="businessFilter" (selectionChange)="reload(0)">
              <mat-option [value]="null">All Businesses</mat-option>
              <mat-option *ngFor="let b of businesses" [value]="b.id">{{ b.name }}</mat-option>
            </mat-select>
          </mat-form-field>
          <button mat-stroked-button (click)="reload(0)">Search</button>
        </div>

        <mat-progress-bar *ngIf="loading" mode="indeterminate"></mat-progress-bar>

        <div class="table-responsive">
          <table mat-table [dataSource]="users">
            <ng-container matColumnDef="username">
              <th mat-header-cell *matHeaderCellDef>Username</th>
              <td mat-cell *matCellDef="let u" class="fw-600">{{ u.username }}</td>
            </ng-container>
            <ng-container matColumnDef="fullName">
              <th mat-header-cell *matHeaderCellDef>Full Name</th>
              <td mat-cell *matCellDef="let u">{{ u.fullName }}</td>
            </ng-container>
            <ng-container matColumnDef="business">
              <th mat-header-cell *matHeaderCellDef>Business</th>
              <td mat-cell *matCellDef="let u">{{ u.businessName || 'Platform (Global)' }}</td>
            </ng-container>
            <ng-container matColumnDef="email">
              <th mat-header-cell *matHeaderCellDef>Email</th>
              <td mat-cell *matCellDef="let u" class="text-muted">{{ u.email }}</td>
            </ng-container>
            <ng-container matColumnDef="roles">
              <th mat-header-cell *matHeaderCellDef>Role</th>
              <td mat-cell *matCellDef="let u">
                <span class="gst-pill" [ngClass]="u.roles.includes('ROLE_SUPER_ADMIN') || u.roles.includes('ROLE_BUSINESS_ADMIN') ? 'inter' : 'intra'">
                  {{ formatRole(u.roles[0]) }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Status</th>
              <td mat-cell *matCellDef="let u">
                <span class="status-badge" [ngClass]="u.active ? 'status-active' : 'status-inactive'">
                  {{ u.active ? 'Active' : 'Disabled' }}
                </span>
              </td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Actions</th>
              <td mat-cell *matCellDef="let u" class="text-right" style="white-space:nowrap;">
                <button mat-icon-button matTooltip="Edit / Reset Password" (click)="openDialog(u)">
                  <mat-icon>edit</mat-icon>
                </button>
                <button mat-icon-button color="warn" matTooltip="Delete"
                        [disabled]="u.username === auth.currentUser()?.username"
                        (click)="confirmDelete(u)">
                  <mat-icon>delete_outline</mat-icon>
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
export class UsersComponent implements OnInit {
  users: User[] = [];
  businesses: Business[] = [];
  columns = ['username', 'fullName', 'business', 'email', 'roles', 'status', 'actions'];
  loading = false;
  search = '';
  businessFilter: number | null = null;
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

  formatRole(r: string): string {
    return (r || '').replace('ROLE_', '').replace('_', ' ');
  }

  reload(page: number): void {
    this.page = page;
    this.loading = true;
    this.api.getUsers(this.search.trim(), this.page, this.size, this.businessFilter).subscribe({
      next: res => {
        this.users = res.content;
        this.total = res.totalElements;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.notify.error(this.notify.extractError(err, 'Failed to load users'));
      }
    });
  }

  onPage(e: PageEvent): void {
    this.size = e.pageSize;
    this.reload(e.pageIndex);
  }

  openDialog(user: User | null): void {
    const ref = this.dialog.open(UserDialogComponent, {
      width: '490px',
      data: { user, businesses: this.businesses }
    });
    ref.afterClosed().subscribe(saved => {
      if (saved) this.reload(this.page);
    });
  }

  confirmDelete(u: User): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      width: '400px',
      data: { title: 'Delete User', message: `Delete user "${u.username}" (${u.fullName})?`, confirmLabel: 'Delete', danger: true }
    });
    ref.afterClosed().subscribe(ok => {
      if (!ok) return;
      this.api.deleteUser(u.id).subscribe({
        next: () => { this.notify.success('User deleted.'); this.reload(this.page); },
        error: err => this.notify.error(this.notify.extractError(err))
      });
    });
  }
}
