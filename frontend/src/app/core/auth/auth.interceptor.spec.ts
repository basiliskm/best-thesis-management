import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { environment } from '../../../environments/environment';
import { fakeToken } from '../../../testing/fake-token';
import { authInterceptor } from './auth.interceptor';
import { AuthService, TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from './auth.service';

describe('authInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  const token = fakeToken(3600);

  beforeEach(() => {
    localStorage.clear();
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
    localStorage.setItem(
      USER_STORAGE_KEY,
      JSON.stringify({ uuid: 'u', email: 'm@example.com', firstname: 'M', lastname: 'P', type: 'CANDIDATE', admin: false, active: true }),
    );
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  it('sends the token to our API', () => {
    http.get(`${environment.apiUrl}/jobs`).subscribe();

    expect(backend.expectOne(`${environment.apiUrl}/jobs`).request.headers.get('Authorization')).toBe(`Bearer ${token}`);
  });

  it('never sends the token anywhere else', () => {
    http.get('https://fonts.example.com/css').subscribe();

    expect(backend.expectOne('https://fonts.example.com/css').request.headers.has('Authorization')).toBe(false);
  });

  it('logs out and goes to the login page when the session is no longer valid', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    http.get(`${environment.apiUrl}/jobs`).subscribe({ error: () => undefined });
    backend.expectOne(`${environment.apiUrl}/jobs`).flush({ code: 'ACCOUNT_DISABLED' }, { status: 401, statusText: 'Unauthorized' });

    expect(TestBed.inject(AuthService).loggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login'], expect.objectContaining({ queryParams: expect.objectContaining({ expired: true }) }));
  });

  it('does the same after a logout from another device (TOKEN_REVOKED), without calling the logout again', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    http.get(`${environment.apiUrl}/jobs`).subscribe({ error: () => undefined });
    backend.expectOne(`${environment.apiUrl}/jobs`).flush({ code: 'TOKEN_REVOKED' }, { status: 401, statusText: 'Unauthorized' });

    backend.expectNone(`${environment.apiUrl}/auth/logout`);
    expect(TestBed.inject(AuthService).loggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login'], expect.anything());
  });

  it('sends the logout with the token of the session that ends, and a 401 on it is not an expired session', () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    TestBed.inject(AuthService).logout();
    const request = backend.expectOne(`${environment.apiUrl}/auth/logout`);
    expect(request.request.headers.get('Authorization')).toBe(`Bearer ${token}`);
    request.flush({ code: 'TOKEN_REVOKED' }, { status: 401, statusText: 'Unauthorized' });

    expect(navigate).not.toHaveBeenCalled();
  });
});
