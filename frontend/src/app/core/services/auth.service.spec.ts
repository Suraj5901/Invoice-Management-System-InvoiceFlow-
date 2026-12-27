import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { environment } from '../../../environments/environment';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        AuthService,
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([])
      ]
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('stores JWT and user profile on login and identifies admin role', () => {
    service.login('admin', 'Admin@123').subscribe(res => {
      expect(res.token).toBe('jwt-abc');
      expect(service.isLoggedIn()).toBeTrue();
      expect(service.isSuperAdmin()).toBeTrue();
      expect(service.isAdmin()).toBeTrue();
      expect(service.isBusinessStaff()).toBeFalse();
    });

    const req = httpMock.expectOne(`${environment.apiUrl}/auth/login`);
    expect(req.request.method).toBe('POST');
    req.flush({
      token: 'jwt-abc',
      tokenType: 'Bearer',
      expiresInMs: 3600000,
      user: {
        id: 1,
        username: 'admin',
        fullName: 'Suraj Pal',
        email: 'admin@ims.local',
        active: true,
        businessId: null,
        businessName: null,
        roles: ['ROLE_SUPER_ADMIN']
      }
    });
  });

  it('clears session and redirects on logout', () => {
    const navSpy = spyOn(router, 'navigate');
    localStorage.setItem('ims_auth_token', 'tok');
    service.logout();
    const req = httpMock.expectOne(`${environment.apiUrl}/auth/logout`);
    req.flush({ message: 'ok' });
    expect(service.getToken()).toBeNull();
    expect(navSpy).toHaveBeenCalledWith(['/login']);
  });
});
