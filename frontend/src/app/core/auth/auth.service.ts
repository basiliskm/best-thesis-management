import { HttpClient, HttpContext, HttpContextToken } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { jwtDecode } from 'jwt-decode';
import { Observable, map, tap } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  AuthResponse,
  RegisterRequest,
  Role,
  SignupRequest,
  User,
  VerificationStarted,
} from '../../shared/interfaces/user';

export const TOKEN_STORAGE_KEY = 'gx.token';
export const USER_STORAGE_KEY = 'gx.user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/auth`;

  private readonly currentUser = signal<User | null>(restoreUser());

  readonly user = this.currentUser.asReadonly();
  readonly loggedIn = computed(() => this.currentUser() !== null);

  token(): string | null {
    const token = read(TOKEN_STORAGE_KEY);
    return token && !isExpired(token) ? token : null;
  }

  hasRole(...roles: Role[]): boolean {
    const user = this.currentUser();
    return !!user && roles.some((role) => (role === 'ADMIN' ? user.admin : user.type === role));
  }

  login(username: string, password: string): Observable<User> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/login`, { username, password }).pipe(
      tap((response) => {
        localStorage.setItem(TOKEN_STORAGE_KEY, response.token);
        localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(response.user));
        this.currentUser.set(response.user);
      }),
      map((response) => response.user),
    );
  }

  requestSignupCode(request: SignupRequest): Observable<VerificationStarted> {
    return this.http.post<VerificationStarted>(`${this.apiUrl}/register/code`, request);
  }

  requestPasswordResetCode(email: string, language: 'el' | 'en'): Observable<VerificationStarted> {
    return this.http.post<VerificationStarted>(`${this.apiUrl}/password-reset/code`, { email, language });
  }

  verifyCode(verificationId: string, code: string): Observable<string> {
    return this.http
      .post<{ verificationToken: string }>(`${this.apiUrl}/verifications/${encodeURIComponent(verificationId)}`, {
        code,
      })
      .pipe(map((response) => response.verificationToken));
  }

  register(request: RegisterRequest): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/register`, request);
  }

  resetPassword(verificationToken: string, password: string, confirmPassword: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/password-reset`, { verificationToken, password, confirmPassword });
  }

  logout(): void {
    const token = this.token();
    if (token) {
      this.http
        .post<void>(`${this.apiUrl}/logout`, null, {
          headers: { Authorization: `Bearer ${token}` },
          context: new HttpContext().set(SESSION_CALL, true),
        })
        .subscribe({ error: () => undefined });
    }
    this.clearSession();
  }

  clearSession(): void {
    clearStorage();
    this.currentUser.set(null);
  }
}

export const SESSION_CALL = new HttpContextToken<boolean>(() => false);

function read(key: string): string | null {
  try {
    return localStorage.getItem(key);
  } catch {
    return null;
  }
}

function clearStorage(): void {
  try {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
  } catch {
    // τίποτα να καθαριστεί
  }
}

function restoreUser(): User | null {
  const token = read(TOKEN_STORAGE_KEY);
  const user = read(USER_STORAGE_KEY);
  if (!token || !user || isExpired(token)) {
    clearStorage();
    return null;
  }
  try {
    return withType(JSON.parse(user) as StoredUser);
  } catch {
    clearStorage();
    return null;
  }
}

type StoredUser = Omit<User, 'type' | 'admin'> & Partial<Pick<User, 'type' | 'admin'>> & { role?: Role };

function withType(user: StoredUser): User {
  if (user.admin !== undefined) {
    return user as User;
  }
  const { role, ...rest } = user;
  return { ...rest, type: role && role !== 'ADMIN' ? role : null, admin: role === 'ADMIN' };
}

export function isExpired(token: string): boolean {
  try {
    const { exp } = jwtDecode<{ exp?: number }>(token);
    return !exp || exp * 1000 <= Date.now();
  } catch {
    return true;
  }
}
