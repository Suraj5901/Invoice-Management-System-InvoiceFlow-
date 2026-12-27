import { Routes } from '@angular/router';
import { adminGuard, authGuard, superAdminGuard } from './core/guards/auth.guard';
import { LayoutComponent } from './shared/components/layout.component';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent)
  },
  {
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
      {
        path: 'dashboard',
        loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent)
      },
      {
        path: 'businesses',
        canActivate: [superAdminGuard],
        loadComponent: () => import('./features/businesses/businesses.component').then(m => m.BusinessesComponent)
      },
      {
        path: 'customers',
        loadComponent: () => import('./features/customers/customers.component').then(m => m.CustomersComponent)
      },
      {
        path: 'products',
        loadComponent: () => import('./features/products/products.component').then(m => m.ProductsComponent)
      },
      {
        path: 'invoices',
        loadComponent: () => import('./features/invoices/invoices-list.component').then(m => m.InvoicesListComponent)
      },
      {
        path: 'invoices/new',
        loadComponent: () => import('./features/invoices/invoice-form.component').then(m => m.InvoiceFormComponent)
      },
      {
        path: 'invoices/:id/edit',
        loadComponent: () => import('./features/invoices/invoice-form.component').then(m => m.InvoiceFormComponent)
      },
      {
        path: 'invoices/:id',
        loadComponent: () => import('./features/invoices/invoice-detail.component').then(m => m.InvoiceDetailComponent)
      },
      {
        path: 'payments',
        loadComponent: () => import('./features/payments/payments.component').then(m => m.PaymentsComponent)
      },
      {
        path: 'reports/sales',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/reports/sales-report.component').then(m => m.SalesReportComponent)
      },
      {
        path: 'reports/pending',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/reports/pending-report.component').then(m => m.PendingReportComponent)
      },
      {
        path: 'users',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/users/users.component').then(m => m.UsersComponent)
      },
      {
        path: 'settings',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/settings/settings.component').then(m => m.SettingsComponent)
      }
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
