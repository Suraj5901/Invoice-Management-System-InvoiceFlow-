import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, MatCardModule, MatFormFieldModule,
    MatInputModule, MatButtonModule, MatIconModule, MatProgressSpinnerModule
  ],
  template: `
    <div class="login-page">
      <div class="login-hero">
        <div class="hero-inner">
          <div class="hero-brand">
            <div class="hero-icon"><mat-icon>receipt_long</mat-icon></div>
            <span>InvoiceFlow</span>
          </div>
          <h1>GST-Compliant Billing &amp; Invoicing Made Simple</h1>
          <p>
            Manage customers, products, automated CGST/SGST &amp; IGST calculations,
            professional PDF tax invoices, partial payments, and real-time financial reports.
          </p>
          <div class="feature-pills">
            <div><mat-icon>verified</mat-icon><span>Automated Indian GST Engine</span></div>
            <div><mat-icon>picture_as_pdf</mat-icon><span>Instant Tax Invoice PDFs</span></div>
            <div><mat-icon>security</mat-icon><span>Role-Based Access Control</span></div>
          </div>
          <div class="hero-footer">
            MCA Semester 1 – Mini Project 1A &bull; University of Mumbai – CDOE
          </div>
        </div>
      </div>

      <div class="login-panel">
        <div class="login-card">
          <div class="mobile-brand">
            <div class="hero-icon"><mat-icon>receipt_long</mat-icon></div>
            <span>InvoiceFlow</span>
          </div>
          <h2>Sign in to your account</h2>
          <p class="subtitle">Enter your credentials to access the Invoice Management System</p>

          <form [formGroup]="form" (ngSubmit)="submit()" class="login-form">
            <mat-form-field appearance="outline" class="w-full">
              <mat-label>Username</mat-label>
              <mat-icon matPrefix style="margin-right:8px;color:#64748b;">person</mat-icon>
              <input matInput formControlName="username" autocomplete="username" placeholder="Enter username" />
              <mat-error *ngIf="form.get('username')?.hasError('required')">Username is required</mat-error>
            </mat-form-field>

            <mat-form-field appearance="outline" class="w-full">
              <mat-label>Password</mat-label>
              <mat-icon matPrefix style="margin-right:8px;color:#64748b;">lock</mat-icon>
              <input matInput [type]="hidePassword ? 'password' : 'text'" formControlName="password"
                     autocomplete="current-password" placeholder="Enter password" />
              <button mat-icon-button matSuffix type="button" (click)="hidePassword = !hidePassword"
                      [attr.aria-label]="hidePassword ? 'Show password' : 'Hide password'">
                <mat-icon>{{ hidePassword ? 'visibility_off' : 'visibility' }}</mat-icon>
              </button>
              <mat-error *ngIf="form.get('password')?.hasError('required')">Password is required</mat-error>
            </mat-form-field>

            <div *ngIf="errorMessage" class="error-banner">
              <mat-icon>error_outline</mat-icon>
              <span>{{ errorMessage }}</span>
            </div>

            <button mat-flat-button type="submit" class="btn-primary submit-btn" [disabled]="loading">
              <mat-spinner *ngIf="loading" diameter="18"></mat-spinner>
              <span>{{ loading ? 'Signing in...' : 'Sign In' }}</span>
            </button>
          </form>

          <div class="demo-note">
            <div class="demo-title">Multi-Tenant Dev Accounts</div>
            <div class="demo-row">
              <span><strong>Super Admin:</strong> <code>admin</code> / <code>Admin&#64;123</code></span>
              <button mat-stroked-button type="button" (click)="fill('admin', 'Admin@123')">Use</button>
            </div>
            <div class="demo-row">
              <span><strong>Apex Admin:</strong> <code>apex_admin</code> / <code>ApexAdmin&#64;123</code></span>
              <button mat-stroked-button type="button" (click)="fill('apex_admin', 'ApexAdmin@123')">Use</button>
            </div>
            <div class="demo-row">
              <span><strong>A.R. Eng Admin:</strong> <code>ar_admin</code> / <code>ArAdmin&#64;123</code></span>
              <button mat-stroked-button type="button" (click)="fill('ar_admin', 'ArAdmin@123')">Use</button>
            </div>
            <div class="demo-row">
              <span><strong>Apex Staff:</strong> <code>staff</code> / <code>Staff&#64;123</code></span>
              <button mat-stroked-button type="button" (click)="fill('staff', 'Staff@123')">Use</button>
            </div>
            <div class="demo-warn">Only Super Admin can create new businesses. Change default passwords via Profile &rarr; Change Password.</div>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .login-page {
      min-height: 100vh;
      display: grid;
      grid-template-columns: 1.1fr 0.9fr;
    }
    .login-hero {
      background: radial-gradient(circle at top right, #312e81 0%, #0f172a 58%);
      color: #f8fafc;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 48px;
    }
    .hero-inner {
      max-width: 500px;
    }
    .hero-brand, .mobile-brand {
      display: flex;
      align-items: center;
      gap: 12px;
      font-size: 22px;
      font-weight: 700;
      margin-bottom: 36px;
    }
    .mobile-brand {
      display: none;
      color: #0f172a;
      margin-bottom: 24px;
    }
    .hero-icon {
      width: 44px;
      height: 44px;
      border-radius: 12px;
      background: linear-gradient(135deg, #6366f1, #4f46e5);
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      box-shadow: 0 8px 20px rgba(99, 102, 241, 0.45);
    }
    h1 {
      font-size: 34px;
      line-height: 1.2;
      font-weight: 700;
      letter-spacing: -0.025em;
      margin: 0 0 16px;
    }
    .login-hero p {
      font-size: 15px;
      line-height: 1.6;
      color: #cbd5e1;
      margin: 0 0 32px;
    }
    .feature-pills {
      display: flex;
      flex-direction: column;
      gap: 14px;
      margin-bottom: 48px;
      div {
        display: flex;
        align-items: center;
        gap: 12px;
        font-size: 14px;
        color: #e2e8f0;
      }
      mat-icon {
        color: #a5b4fc;
      }
    }
    .hero-footer {
      font-size: 12px;
      color: #94a3b8;
      border-top: 1px solid rgba(255,255,255,0.12);
      padding-top: 16px;
    }
    .login-panel {
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 40px;
      background: #ffffff;
    }
    .login-card {
      width: 100%;
      max-width: 420px;
      h2 {
        margin: 0 0 6px;
        font-size: 26px;
        font-weight: 700;
        color: #0f172a;
        letter-spacing: -0.02em;
      }
      .subtitle {
        margin: 0 0 28px;
        font-size: 14px;
        color: #64748b;
      }
    }
    .login-form {
      display: flex;
      flex-direction: column;
      gap: 8px;
    }
    .w-full { width: 100%; }
    .error-banner {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 10px 12px;
      border-radius: 8px;
      background: #fee2e2;
      color: #991b1b;
      font-size: 13px;
      margin-bottom: 8px;
    }
    .submit-btn {
      height: 46px;
      border-radius: 10px;
      font-size: 15px;
      font-weight: 600;
      margin-top: 6px;
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 10px;
    }
    .demo-note {
      margin-top: 28px;
      padding: 14px 16px;
      background: #f8fafc;
      border: 1px solid #e2e8f0;
      border-radius: 10px;
      font-size: 12.5px;
      color: #334155;
    }
    .demo-title {
      font-weight: 600;
      font-size: 11.5px;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      color: #64748b;
      margin-bottom: 8px;
    }
    .demo-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 6px;
      button {
        height: 28px;
        line-height: 28px;
        font-size: 12px;
        padding: 0 12px;
      }
      code {
        background: #e2e8f0;
        padding: 1px 5px;
        border-radius: 4px;
        font-size: 12px;
      }
    }
    .demo-warn {
      margin-top: 6px;
      font-size: 11px;
      color: #64748b;
    }
    @media (max-width: 960px) {
      .login-page { grid-template-columns: 1fr; }
      .login-hero { display: none; }
      .mobile-brand { display: flex; }
      .login-panel { padding: 24px; }
    }
  `]
})
export class LoginComponent {
  hidePassword = true;
  loading = false;
  errorMessage = '';

  form;

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private notify: NotificationService,
    private router: Router
  ) {
    this.form = this.fb.group({
      username: ['', Validators.required],
      password: ['', Validators.required]
    });
    if (this.auth.isLoggedIn()) {
      this.router.navigate(['/dashboard']);
    }
  }

  fill(username: string, password: string): void {
    this.form.setValue({ username, password });
    this.errorMessage = '';
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading = true;
    this.errorMessage = '';
    const { username, password } = this.form.value;

    this.auth.login(username!, password!).subscribe({
      next: res => {
        this.notify.success(`Welcome back, ${res.user.fullName}!`);
        this.router.navigate(['/dashboard']);
      },
      error: err => {
        this.loading = false;
        this.errorMessage = this.notify.extractError(err, 'Invalid username or password');
      }
    });
  }
}
