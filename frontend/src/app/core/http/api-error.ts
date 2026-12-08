import { HttpErrorResponse } from '@angular/common/http';

import { I18nService } from '../i18n/i18n.service';

export interface ApiErrorBody {
  code: string;
  description: string;
  errors?: Record<string, string>;
}

export function apiErrorBody(error: unknown): ApiErrorBody | null {
  if (error instanceof HttpErrorResponse && error.error && typeof error.error === 'object' && 'code' in error.error) {
    return error.error as ApiErrorBody;
  }
  return null;
}

export function apiErrorMessage(error: unknown, i18n: I18nService): string {
  if (!(error instanceof HttpErrorResponse)) {
    return i18n.t('error.UNEXPECTED');
  }
  if (error.status === 0) {
    return i18n.t('error.NETWORK');
  }
  const body = apiErrorBody(error);
  if (body?.code && i18n.has('error.' + body.code)) {
    return i18n.t('error.' + body.code);
  }
  if (body?.description) {
    return body.description;
  }
  return i18n.t('error.status', { status: error.status });
}
