import { Component, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';
import { MatDialog } from '@angular/material/dialog';
import { AuthService } from '../../core/services/auth.service';
import { ChangePasswordDialogComponent } from './change-password-dialog.component';

interface NavItem {
  label: string;
  icon: string;
  route: string;
  exactOptions: { exact: boolean };
}

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [
    CommonModule, RouterModule, MatSidenavModule, MatToolbarModule,
    MatIconModule, MatButtonModule, MatMenuModule, MatDividerModule
  ],
  template: `
    <mat-sidenav-container class="app-shell">
      <mat-sidenav #drawer
                   class="app-sidebar no-print"
                   [mode]="isMobile() ? 'over' : 'side'"
                   [opened]="!isMobile()">
        <div class="brand">
          <div class="brand-icon"><mat-icon>receipt_long</mat-icon></div>
          <div style="overflow:hidden;">
            <div class="brand-name">InvoiceFlow</div>
            <div class="brand-tag">{{ auth.isSuperAdmin() ? 'Multi-Tenant Admin' : auth.businessName() }}</div>
          </div>
        </div>

        <nav class="sidebar-nav">
          <div class="nav-section">{{ roleLabel() }}</div>
          <a *ngFor="let item of navItems(); trackBy: trackByRoute"
             [routerLink]="item.route"
             routerLinkActive="active"
             [routerLinkActiveOptions]="item.exactOptions"
             (click)="isMobile() && drawer.close()"
             class="nav-item">
            <mat-icon>{{ item.icon }}</mat-icon>
            <span>{{ item.label }}</span>
          </a>

          <mat-divider style="margin:12px 0;border-color:rgba(255,255,255,0.08);"></mat-divider>
          <a class="nav-item" (click)="openChangePassword()" style="cursor:pointer;">
            <mat-icon>lock_reset</mat-icon>
            <span>Profile / Password</span>
          </a>
          <a class="nav-item logout-link" (click)="auth.logout()" style="cursor:pointer;">
            <mat-icon>logout</mat-icon>
            <span>Logout</span>
          </a>
        </nav>

        <div class="sidebar-footer">
          <div class="user-card">
            <div class="avatar">{{ initials() }}</div>
            <div class="user-info">
              <div class="user-name">{{ auth.currentUser()?.fullName }}</div>
              <div class="user-role">{{ roleLabel() }}</div>
            </div>
          </div>
        </div>
      </mat-sidenav>

      <mat-sidenav-content class="app-main">
        <mat-toolbar class="app-topbar no-print">
          <button mat-icon-button (click)="drawer.toggle()" aria-label="Toggle navigation">
            <mat-icon>menu</mat-icon>
          </button>

          <div class="biz-chip" [class.super]="auth.isSuperAdmin()">
            <mat-icon>{{ auth.isSuperAdmin() ? 'admin_panel_settings' : 'business' }}</mat-icon>
            <span>{{ auth.businessName() }}</span>
          </div>

          <span class="spacer"></span>

          <button *ngIf="!auth.isSuperAdmin()" mat-flat-button class="btn-primary quick-btn" routerLink="/invoices/new">
            <mat-icon>add</mat-icon>
            <span>New Invoice</span>
          </button>

          <button mat-button [matMenuTriggerFor]="userMenu" class="profile-trigger">
            <span class="mini-avatar">{{ initials() }}</span>
            <span class="profile-name">{{ auth.currentUser()?.username }}</span>
            <mat-icon>expand_more</mat-icon>
          </button>
          <mat-menu #userMenu="matMenu">
            <div class="menu-header">
              <div class="fw-600">{{ auth.currentUser()?.fullName }}</div>
              <div class="text-muted" style="font-size:12px;">{{ auth.currentUser()?.email }}</div>
              <div class="text-muted" style="font-size:11px;margin-top:2px;">{{ auth.businessName() }}</div>
            </div>
            <mat-divider></mat-divider>
            <button mat-menu-item (click)="openChangePassword()">
              <mat-icon>lock_reset</mat-icon>
              <span>Change Password</span>
            </button>
            <button mat-menu-item (click)="auth.logout()">
              <mat-icon style="color:#b91c1c;">logout</mat-icon>
              <span style="color:#b91c1c;">Sign Out</span>
            </button>
          </mat-menu>
        </mat-toolbar>

        <main class="app-content">
          <router-outlet></router-outlet>
        </main>
      </mat-sidenav-content>
    </mat-sidenav-container>
  `,
  styles: [`
    .app-shell { height: 100vh; }
    .app-sidebar {
      width: 260px;
      background: var(--ims-sidebar-bg);
      color: #e2e8f0;
      border-right: none;
      display: flex;
      flex-direction: column;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 20px 20px 18px;
      border-bottom: 1px solid rgba(255,255,255,0.08);
    }
    .brand-icon {
      width: 40px;
      height: 40px;
      border-radius: 10px;
      background: linear-gradient(135deg, #6366f1, #4f46e5);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      flex-shrink: 0;
    }
    .brand-name { font-size: 17px; font-weight: 700; color: #fff; letter-spacing: -0.02em; }
    .brand-tag {
      font-size: 11px;
      color: #94a3b8;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .sidebar-nav { padding: 14px 12px; flex: 1; overflow-y: auto; }
    .nav-section {
      font-size: 10.5px;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.08em;
      color: #64748b;
      padding: 8px 12px 6px;
    }
    .nav-item {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 10px 12px;
      margin-bottom: 2px;
      border-radius: 8px;
      color: #cbd5e1;
      text-decoration: none;
      font-size: 13.5px;
      font-weight: 500;
      transition: background 0.15s, color 0.15s;
      mat-icon { font-size: 20px; width: 20px; height: 20px; color: #94a3b8; }
      &:hover { background: var(--ims-sidebar-hover); color: #fff; mat-icon { color: #e2e8f0; } }
      &.active { background: var(--ims-primary); color: #fff; mat-icon { color: #fff; } }
      &.logout-link:hover { background: rgba(185,28,28,0.2); color: #fecaca; mat-icon { color: #fca5a5; } }
    }
    .sidebar-footer { padding: 14px 16px; border-top: 1px solid rgba(255,255,255,0.08); }
    .user-card { display: flex; align-items: center; gap: 10px; }
    .avatar {
      width: 34px; height: 34px; border-radius: 50%; background: #334155; color: #f8fafc;
      font-weight: 600; font-size: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0;
    }
    .user-info { overflow: hidden; }
    .user-name { font-size: 12.5px; font-weight: 600; color: #f8fafc; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .user-role { font-size: 11px; color: #94a3b8; }
    .app-topbar { background: #fff; border-bottom: 1px solid var(--ims-border); position: sticky; top: 0; z-index: 20; height: 60px; gap: 10px; }
    .biz-chip {
      display: inline-flex; align-items: center; gap: 8px;
      padding: 6px 14px; border-radius: 999px;
      background: #eef2ff; color: #3730a3; border: 1px solid #c7d2fe;
      font-size: 13.5px; font-weight: 700;
      mat-icon { font-size: 18px; width: 18px; height: 18px; }
      &.super { background: #fef3c7; color: #92400e; border-color: #fde68a; }
    }
    .spacer { flex: 1; }
    .quick-btn { border-radius: 8px; margin-right: 4px; }
    .profile-trigger {
      display: inline-flex; align-items: center;
      ::ng-deep .mdc-button__label { display: inline-flex; align-items: center; gap: 6px; }
      mat-icon { margin: 0 !important; order: 3; }
    }
    .mini-avatar {
      width: 28px; height: 28px; border-radius: 50%; background: var(--ims-primary-light); color: var(--ims-primary);
      font-size: 11px; font-weight: 700; display: inline-flex; align-items: center; justify-content: center;
    }
    .profile-name { font-size: 13px; font-weight: 500; }
    .menu-header { padding: 10px 16px; }
    .app-content { min-height: calc(100vh - 60px); background: var(--ims-bg); }
    @media (max-width: 900px) {
      .profile-name, .quick-btn span { display: none; }
      .biz-chip { font-size: 12px; padding: 4px 10px; }
    }
  `]
})
export class LayoutComponent {
  isMobile = signal(window.innerWidth < 960);

  readonly roleLabel = computed(() => {
    if (this.auth.isSuperAdmin()) return 'Super Admin';
    if (this.auth.isBusinessAdmin()) return 'Business Admin';
    return 'Business Staff';
  });

  readonly navItems = computed<NavItem[]>(() => {
    if (this.auth.isSuperAdmin()) {
      return [
        { label: 'Dashboard', icon: 'dashboard', route: '/dashboard', exactOptions: { exact: true } },
        { label: 'Business Management', icon: 'business', route: '/businesses', exactOptions: { exact: false } },
        { label: 'User Management', icon: 'manage_accounts', route: '/users', exactOptions: { exact: false } },
        { label: 'Invoice History', icon: 'history', route: '/invoices', exactOptions: { exact: false } },
        { label: 'System Reports', icon: 'bar_chart', route: '/reports/sales', exactOptions: { exact: false } }
      ];
    }
    if (this.auth.isBusinessAdmin()) {
      return [
        { label: 'Dashboard', icon: 'dashboard', route: '/dashboard', exactOptions: { exact: true } },
        { label: 'Customers', icon: 'groups', route: '/customers', exactOptions: { exact: false } },
        { label: 'Products', icon: 'inventory_2', route: '/products', exactOptions: { exact: false } },
        { label: 'Create Invoice', icon: 'add_circle_outline', route: '/invoices/new', exactOptions: { exact: true } },
        { label: 'Invoice History', icon: 'history', route: '/invoices', exactOptions: { exact: false } },
        { label: 'Payments', icon: 'payments', route: '/payments', exactOptions: { exact: false } },
        { label: 'Reports', icon: 'bar_chart', route: '/reports/sales', exactOptions: { exact: false } },
        { label: 'Pending Payments', icon: 'pending_actions', route: '/reports/pending', exactOptions: { exact: false } },
        { label: 'Business Settings', icon: 'settings', route: '/settings', exactOptions: { exact: false } },
        { label: 'User Management', icon: 'manage_accounts', route: '/users', exactOptions: { exact: false } }
      ];
    }
    return [
      { label: 'Dashboard', icon: 'dashboard', route: '/dashboard', exactOptions: { exact: true } },
      { label: 'Customers', icon: 'groups', route: '/customers', exactOptions: { exact: false } },
      { label: 'Products', icon: 'inventory_2', route: '/products', exactOptions: { exact: false } },
      { label: 'Create Invoice', icon: 'add_circle_outline', route: '/invoices/new', exactOptions: { exact: true } },
      { label: 'Invoice History', icon: 'history', route: '/invoices', exactOptions: { exact: false } }
    ];
  });

  readonly initials = computed(() => {
    const name = this.auth.currentUser()?.fullName || 'U';
    return name.split(' ').filter(Boolean).slice(0, 2).map(w => w[0].toUpperCase()).join('');
  });

  constructor(public auth: AuthService, private dialog: MatDialog) {
    window.addEventListener('resize', () => this.isMobile.set(window.innerWidth < 960));
  }

  trackByRoute(_index: number, item: NavItem): string {
    return item.route;
  }

  openChangePassword(): void {
    this.dialog.open(ChangePasswordDialogComponent, { width: '420px' });
  }
}
