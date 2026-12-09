import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../../environments/environment';
import { User } from '../../shared/interfaces/user';
import { fakeToken } from '../../../testing/fake-token';
import { AuthService, TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from './auth.service';

const MARIA: User = {
  uuid: 'u-1',
  username: 'maria',
  email: 'maria@example.com',
  firstname: 'Maria',
  lastname: 'P',
  role: 'CANDIDATE',
  active: true,
};

describe('AuthService', () => {
  function create(): { auth: AuthService; http: HttpTestingController } {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    return { auth: TestBed.inject(AuthService), http: TestBed.inject(HttpTestingController) };
  }

  beforeEach(() => {
    localStorage.clear();
    TestBed.resetTestingModule();
  });

  it('keeps the token and the user after a login', () => {
    const { auth, http } = create();
    const token = fakeToken(3600);

    auth.login('maria', 'secret').subscribe();
    const request = http.expectOne(`${environment.apiUrl}/auth/login`);
    expect(request.request.body).toEqual({ username: 'maria', password: 'secret' });
    request.flush({ token, expiresIn: 3600, user: MARIA });

    expect(auth.loggedIn()).toBe(true);
    expect(auth.hasRole('CANDIDATE')).toBe(true);
    expect(auth.hasRole('RECRUITER', 'ADMIN')).toBe(false);
    expect(auth.token()).toBe(token);
    expect(localStorage.getItem(TOKEN_STORAGE_KEY)).toBe(token);
  });

  it('restores a valid session on start', () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, fakeToken(3600));
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(MARIA));

    expect(create().auth.user()?.email).toBe('maria@example.com');
  });

  it('forgets an expired session on start', () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, fakeToken(-10));
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(MARIA));

    const { auth } = create();

    expect(auth.loggedIn()).toBe(false);
    expect(auth.token()).toBeNull();
    expect(localStorage.getItem(USER_STORAGE_KEY)).toBeNull();
  });

  it('logs out here at once and tells the server, with the token of the session', () => {
    const token = fakeToken(3600);
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(MARIA));
    const { auth, http } = create();

    auth.logout();

    expect(auth.loggedIn()).toBe(false);
    expect(localStorage.length).toBe(0);
    const request = http.expectOne(`${environment.apiUrl}/auth/logout`);
    expect(request.request.method).toBe('POST');
    expect(request.request.headers.get('Authorization')).toBe(`Bearer ${token}`);
    request.flush(null, { status: 204, statusText: 'No Content' });
  });

  it('stays logged out even if the server does not answer the logout', () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, fakeToken(3600));
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(MARIA));
    const { auth, http } = create();

    auth.logout();
    http.expectOne(`${environment.apiUrl}/auth/logout`).error(new ProgressEvent('offline'));

    expect(auth.loggedIn()).toBe(false);
  });

  it('does not call the server when there is no session to end', () => {
    const { auth, http } = create();

    auth.logout();

    http.expectNone(`${environment.apiUrl}/auth/logout`);
    expect(auth.loggedIn()).toBe(false);
  });

  it('clears only the local session when the server has already refused the token', () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, fakeToken(3600));
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(MARIA));
    const { auth, http } = create();

    auth.clearSession();

    http.expectNone(`${environment.apiUrl}/auth/logout`);
    expect(auth.loggedIn()).toBe(false);
  });
});
