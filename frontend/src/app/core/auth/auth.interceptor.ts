import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';
import { AuthService, SESSION_CALL } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const sessionCall = request.context.get(SESSION_CALL);
  const token = sessionCall ? null : auth.token();
  const toOurApi = request.url.startsWith(environment.apiUrl);
  const authorized =
    token && toOurApi ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;

  return next(authorized).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && token && toOurApi) {
        auth.clearSession();
        void router.navigate(['/login'], { queryParams: { returnUrl: router.url, expired: true } });
      }
      return throwError(() => error);
    }),
  );
};
