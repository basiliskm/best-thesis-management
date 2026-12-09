import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Observable, of, throwError } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { I18nService } from '../../core/i18n/i18n.service';
import { VerificationStarted } from '../../shared/interfaces/user';
import { VerificationDialog, VerificationDialogData } from './verification-dialog';

function started(id: string, resendAfterSeconds = 60): VerificationStarted {
  return { verificationId: id, expiresAt: new Date(Date.now() + 10 * 60_000).toISOString(), resendAfterSeconds };
}

function apiError(status: number, code: string): HttpErrorResponse {
  return new HttpErrorResponse({ status, error: { code, description: code } });
}

describe('VerificationDialog', () => {
  afterEach(() => vi.useRealTimers());

  function render(
    options: {
      verifyCode?: (id: string, code: string) => Observable<string>;
      data?: Partial<VerificationDialogData>;
      lang?: 'el' | 'en';
    } = {},
  ) {
    TestBed.resetTestingModule();
    const close = vi.fn();
    const verifyCode = vi.fn(options.verifyCode ?? (() => of('token-1')));
    const data: VerificationDialogData = {
      email: 'maria@example.com',
      started: started('v-1'),
      purpose: 'signup',
      resend: vi.fn(() => of(started('v-2'))),
      resent: vi.fn(),
      ...options.data,
    };
    TestBed.configureTestingModule({
      imports: [VerificationDialog],
      providers: [
        { provide: DIALOG_DATA, useValue: data },
        { provide: DialogRef, useValue: { close } },
        { provide: AuthService, useValue: { verifyCode } },
      ],
    });
    TestBed.inject(I18nService).setLang(options.lang ?? 'en');
    const fixture = TestBed.createComponent(VerificationDialog);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    const input = element.querySelector<HTMLInputElement>('#verification-code')!;
    const type = (value: string) => {
      input.value = value;
      input.dispatchEvent(new Event('input'));
      fixture.detectChanges();
    };
    const submit = () => {
      element.querySelector('form')!.dispatchEvent(new Event('submit'));
      fixture.detectChanges();
    };
    return { fixture, dialog: fixture.componentInstance, element, input, type, submit, close, verifyCode, data };
  }

  it('says where the code went, and for a reset only if the account exists', () => {
    expect(render().element.textContent).toContain('We sent a 5-digit code to maria@example.com.');
    expect(render().element.textContent).toContain('Valid for 10 minutes.');

    const reset = render({ data: { purpose: 'reset' }, lang: 'el' });
    expect(reset.element.textContent).toContain('Αν υπάρχει λογαριασμός με το maria@example.com');
  });

  it('keeps only digits, so a pasted «48 213» still works', () => {
    const { type, input, dialog } = render();

    type('48 213');
    expect(dialog.code.value).toBe('48213');
    expect(input.value).toBe('48213');

    type('12a34567');
    expect(dialog.code.value).toBe('12345');
  });

  it('does not ask the server until the code has 5 digits', () => {
    const { type, submit, verifyCode, element } = render();

    type('123');
    submit();

    expect(verifyCode).not.toHaveBeenCalled();
    expect(element.querySelector('.invalid-feedback')?.textContent).toContain('The code has 5 digits.');
  });

  it('closes with the token when the code is right', () => {
    const { type, submit, verifyCode, close } = render();

    type('48213');
    submit();

    expect(verifyCode).toHaveBeenCalledWith('v-1', '48213');
    expect(close).toHaveBeenCalledWith('token-1');
  });

  it('stays open on a wrong code, says so and empties the box', () => {
    const { type, submit, close, element, dialog } = render({
      verifyCode: () => throwError(() => apiError(400, 'VERIFICATION_CODE_INVALID')),
    });

    type('11111');
    submit();

    expect(close).not.toHaveBeenCalled();
    expect(element.querySelector('.alert-danger')?.textContent).toContain('Wrong code.');
    expect(dialog.code.value).toBe('');
  });

  it('offers a new code only after the wait, and checks the next code against it', () => {
    vi.useFakeTimers();
    const { fixture, element, data, type, submit, verifyCode } = render();
    const resendButton = () =>
      Array.from(element.querySelectorAll('button')).find((b) => b.textContent?.includes('Send a new code'));

    expect(element.textContent).toContain('You can ask for a new code in 60 s.');
    expect(resendButton()).toBeUndefined();

    vi.advanceTimersByTime(60_000);
    fixture.detectChanges();
    resendButton()!.click();
    fixture.detectChanges();

    expect(data.resend).toHaveBeenCalledOnce();
    expect(data.resent).toHaveBeenCalledWith(expect.objectContaining({ verificationId: 'v-2' }));
    expect(element.textContent).toContain('A new code is on its way');
    expect(element.textContent).toContain('You can ask for a new code in 60 s.');

    type('48213');
    submit();
    expect(verifyCode).toHaveBeenCalledWith('v-2', '48213');
  });

  it('shows why a new code was refused', () => {
    vi.useFakeTimers();
    const { fixture, element } = render({
      data: { started: started('v-1', 0), resend: () => throwError(() => apiError(429, 'VERIFICATION_TOO_MANY_REQUESTS')) },
    });

    Array.from(element.querySelectorAll('button')).find((b) => b.textContent?.includes('Send a new code'))!.click();
    fixture.detectChanges();

    expect(element.querySelector('.alert-danger')?.textContent).toContain('Too many codes for this email.');
  });

  it('closes without a token on Cancel and on Escape', () => {
    const { element, close } = render();

    Array.from(element.querySelectorAll('button')).find((b) => b.textContent?.includes('Cancel'))!.click();
    element.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));

    expect(close).toHaveBeenCalledTimes(2);
    expect(close).toHaveBeenCalledWith();
  });
});
