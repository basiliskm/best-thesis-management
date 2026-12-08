import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { environment } from '../../../environments/environment';
import { User } from '../../shared/interfaces/user';
import { fakeToken } from '../../../testing/fake-token';
import { AuthService, TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from './auth.service';

const MARIA: User = {
  uuid: 'u-1',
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

    auth.login('maria@example.com', 'secret').subscribe();
    http.expectOne(`${environment.apiUrl}/auth/login`).flush({ token, expiresIn: 3600, user: MARIA });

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

  it('logs out completely', () => {
    localStorage.setItem(TOKEN_STORAGE_KEY, fakeToken(3600));
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(MARIA));
    const { auth } = create();

    auth.logout();

    expect(auth.loggedIn()).toBe(false);
    expect(localStorage.length).toBe(0);
  });
});
