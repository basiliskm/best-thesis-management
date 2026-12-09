import { Dialog } from '@angular/cdk/dialog';
import { Injectable, inject } from '@angular/core';
import { Observable, filter, map, of, switchMap, tap } from 'rxjs';

import { VerificationStarted } from '../../shared/interfaces/user';
import { VerificationDialog, VerificationDialogData } from './verification-dialog';

@Injectable()
export class EmailVerification {
  private readonly dialog = inject(Dialog);
  private pending: { email: string; started: VerificationStarted } | null = null;

  verify(email: string, purpose: VerificationDialogData['purpose'], send: () => Observable<VerificationStarted>)
    : Observable<string> {
    const address = email.trim().toLowerCase();
    const pending = this.pending;
    const started$ =
      pending && pending.email === address && Date.parse(pending.started.expiresAt) > Date.now()
        ? of(pending.started)
        : send().pipe(tap((started) => (this.pending = { email: address, started })));

    return started$.pipe(
      switchMap((started) =>
        this.dialog.open<string, VerificationDialogData, VerificationDialog>(VerificationDialog, {
          data: {
            email: address,
            started,
            purpose,
            resend: send,
            resent: (next) => (this.pending = { email: address, started: next }),
          },
          ariaLabelledBy: 'verification-title',
          disableClose: true,
          width: '28rem',
          maxWidth: 'calc(100vw - 2rem)',
        }).closed,
      ),
      filter((token): token is string => !!token),
      // Ο κωδικός επιβεβαιώθηκε: δεν ξαναχρησιμοποιείται.
      map((token) => {
        this.pending = null;
        return token;
      }),
    );
  }

  forget(): void {
    this.pending = null;
  }
}
