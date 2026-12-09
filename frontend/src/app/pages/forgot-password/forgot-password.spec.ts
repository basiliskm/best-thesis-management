import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Observable, map, of, throwError } from 'rxjs';

import { EmailVerification } from '../../components/verification-dialog/email-verification';
import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { VerificationStarted } from '../../shared/interfaces/user';
import { ForgotPassword } from './forgot-password';

const STARTED: VerificationStarted = { verificationId: 'v-1', expiresAt: '2099-01-01T00:00:00Z', resendAfterSeconds: 60 };

describe('ForgotPassword', () => {
  function render(options: { resetPassword?: () => Observable<unknown> } = {}) {
    TestBed.resetTestingModule();
    const requestPasswordResetCode = vi.fn(() => of(STARTED));
    const resetPassword = vi.fn(options.resetPassword ?? (() => of(undefined)));
    const verify = vi.fn((_email: string, _purpose: string, send: () => Observable<VerificationStarted>) =>
      send().pipe(map(() => 'token-1')),
    );
    const forget = vi.fn();
    TestBed.configureTestingModule({
      imports: [ForgotPassword],
      providers: [provideRouter([]), { provide: AuthService, useValue: { requestPasswordResetCode, resetPassword } }],
    });
    TestBed.overrideComponent(ForgotPassword, {
      set: { providers: [{ provide: EmailVerification, useValue: { verify, forget } }] },
    });
    TestBed.inject(I18nService).setLang('el');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(ForgotPassword);
    fixture.detectChanges();
    const page = fixture.componentInstance;
    const element = fixture.nativeElement as HTMLElement;
    const sendCode = (email: string) => {
      page.emailForm.setValue({ email });
      page.sendCode();
      fixture.detectChanges();
    };
    const setPasswords = (password: string, confirmPassword: string) => {
      page.passwordForm.setValue({ password, confirmPassword });
      page.submit();
      fixture.detectChanges();
    };
    return { page, element, navigate, requestPasswordResetCode, resetPassword, verify, forget, sendCode, setPasswords };
  }

  it('sends no code for an invalid email', () => {
    const { verify, sendCode, element } = render();

    sendCode('maria@');

    expect(verify).not.toHaveBeenCalled();
    expect(element.querySelector('.invalid-feedback')?.textContent).toContain('Γράψε ένα έγκυρο email.');
  });

  it('asks for a code in the language of the screen, then for the new password', () => {
    const { page, element, verify, requestPasswordResetCode, sendCode } = render();

    sendCode('Maria@Example.com');

    expect(verify).toHaveBeenCalledWith('maria@example.com', 'reset', expect.any(Function));
    expect(requestPasswordResetCode).toHaveBeenCalledWith('maria@example.com', 'el');
    expect(page.step()).toBe('password');
    expect(element.textContent).toContain('Διάλεξε νέο κωδικό για το maria@example.com.');
  });

  it('changes the password with the token and goes to the login with the email filled in', () => {
    const { resetPassword, navigate, sendCode, setPasswords } = render();
    sendCode('maria@example.com');

    setPasswords('Newer#456', 'Newer#456');

    expect(resetPassword).toHaveBeenCalledWith('token-1', 'Newer#456', 'Newer#456');
    expect(navigate).toHaveBeenCalledWith(['/login'], {
      queryParams: { reset: 1 },
      state: { username: 'maria@example.com' },
    });
  });

  it('refuses a weak password or two different ones', () => {
    const { resetPassword, sendCode, setPasswords } = render();
    sendCode('maria@example.com');

    setPasswords('short', 'short');
    setPasswords('Newer#456', 'Newer#457');

    expect(resetPassword).not.toHaveBeenCalled();
  });

  it('starts again when the confirmation has expired', () => {
    const expired = new HttpErrorResponse({
      status: 400,
      error: { code: 'VERIFICATION_TOKEN_INVALID', description: 'expired' },
    });
    const { page, element, forget, sendCode, setPasswords } = render({ resetPassword: () => throwError(() => expired) });
    sendCode('maria@example.com');

    setPasswords('Newer#456', 'Newer#456');

    expect(page.step()).toBe('email');
    expect(forget).toHaveBeenCalled();
    expect(element.querySelector('.alert-danger')?.textContent).toContain('Ξεκίνα πάλι.');
  });
});
