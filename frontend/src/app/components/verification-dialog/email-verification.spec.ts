import { Dialog } from '@angular/cdk/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';

import { VerificationStarted } from '../../shared/interfaces/user';
import { EmailVerification } from './email-verification';
import { VerificationDialogData } from './verification-dialog';

function started(id: string, minutesLeft = 10): VerificationStarted {
  return { verificationId: id, expiresAt: new Date(Date.now() + minutesLeft * 60_000).toISOString(), resendAfterSeconds: 60 };
}

describe('EmailVerification', () => {
  function create(...results: (string | undefined)[]) {
    TestBed.resetTestingModule();
    const open = vi.fn(() => ({ closed: of(results.shift()) }));
    TestBed.configureTestingModule({ providers: [EmailVerification, { provide: Dialog, useValue: { open } }] });
    const data = (call: number) => (open.mock.calls[call] as unknown[])[1] as { data: VerificationDialogData };
    return { verification: TestBed.inject(EmailVerification), open, data };
  }

  it('sends the code, opens the popup and gives back the token', () => {
    const { verification, open, data } = create('token-1');
    const send = vi.fn(() => of(started('v-1')));
    const tokens: string[] = [];

    verification.verify(' Maria@Example.com ', 'signup', send).subscribe((token) => tokens.push(token));

    expect(send).toHaveBeenCalledOnce();
    expect(open).toHaveBeenCalledOnce();
    expect(data(0).data).toEqual(expect.objectContaining({ email: 'maria@example.com', purpose: 'signup', resend: send }));
    expect(tokens).toEqual(['token-1']);
  });

  it('reopens the same popup without a new code when the user closed it and tries again', () => {
    const { verification, open } = create(undefined, 'token-1');
    const send = vi.fn(() => of(started('v-1')));
    const tokens: string[] = [];

    verification.verify('maria@example.com', 'signup', send).subscribe((token) => tokens.push(token));
    verification.verify('MARIA@example.com', 'signup', send).subscribe((token) => tokens.push(token));

    expect(send).toHaveBeenCalledOnce();
    expect(open).toHaveBeenCalledTimes(2);
    expect(tokens).toEqual(['token-1']);
  });

  it('remembers a code sent again from the popup', () => {
    const { verification, open, data } = create(undefined, undefined);
    const send = vi.fn(() => of(started('v-1')));

    verification.verify('maria@example.com', 'signup', send).subscribe();
    data(0).data.resent!(started('v-2'));
    verification.verify('maria@example.com', 'signup', send).subscribe();

    expect(send).toHaveBeenCalledOnce();
    expect(data(1).data.started.verificationId).toBe('v-2');
    expect(open).toHaveBeenCalledTimes(2);
  });

  it('asks a new code for another email, after an expired code, or once a code was used', () => {
    // Όλα ακυρώνονται, εκτός από το 5ο popup που δίνει token.
    const { verification } = create(undefined, undefined, undefined, undefined, 'token-1', undefined);
    const send = vi.fn(() => of(started('v-1')));
    const expired = vi.fn(() => of(started('v-old', -1)));

    verification.verify('maria@example.com', 'signup', send).subscribe();
    verification.verify('other@example.com', 'signup', send).subscribe();
    expect(send).toHaveBeenCalledTimes(2);

    verification.verify('nikos@example.com', 'signup', expired).subscribe();
    verification.verify('nikos@example.com', 'signup', expired).subscribe();
    expect(expired).toHaveBeenCalledTimes(2);

    verification.verify('nikos@example.com', 'signup', send).subscribe();
    verification.verify('nikos@example.com', 'signup', send).subscribe();
    expect(send).toHaveBeenCalledTimes(4);
  });

  it('passes the error of the request on, without a popup', () => {
    const { verification, open } = create();
    const taken = new HttpErrorResponse({ status: 409, error: { code: 'EmailAlreadyExists', description: '' } });
    const error = vi.fn();

    verification.verify('maria@example.com', 'signup', () => throwError(() => taken)).subscribe({ error });

    expect(error).toHaveBeenCalledWith(taken);
    expect(open).not.toHaveBeenCalled();
  });
});
