import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { AppComponent } from './app.component';
import { adminGuard, authGuard } from './core/guards/auth.guard';
import { AuthService } from './core/services/auth.service';
import { ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';

describe('AppComponent & Guards', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'login', component: AppComponent }, { path: 'dashboard', component: AppComponent }])
      ]
    }).compileComponents();
  });

  it('creates the root app component', () => {
    const fixture = TestBed.createComponent(AppComponent);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('redirects unauthenticated users to /login via authGuard', () => {
    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );
    const router = TestBed.inject(Router);
    expect(router.serializeUrl(result as any)).toBe('/login');
  });

  it('blocks non-admin users via adminGuard', () => {
    const auth = TestBed.inject(AuthService);
    spyOn(auth, 'isLoggedIn').and.returnValue(true);
    spyOn(auth, 'isAdmin').and.returnValue(false);

    const result = TestBed.runInInjectionContext(() =>
      adminGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );
    const router = TestBed.inject(Router);
    expect(router.serializeUrl(result as any)).toBe('/dashboard');
  });
});
