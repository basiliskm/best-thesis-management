import { AbstractControl, ValidationErrors } from '@angular/forms';

export const VAT_PATTERN = /^[0-9]{9}$/;

// Το ελληνικό ΑΦΜ: το τελευταίο ψηφίο είναι ψηφίο ελέγχου.
export function isValidVat(value: string): boolean {
  if (!VAT_PATTERN.test(value) || value === '000000000') {
    return false;
  }
  let sum = 0;
  for (let i = 0; i < 8; i++) {
    sum += Number(value[i]) * 2 ** (8 - i);
  }
  return (sum % 11) % 10 === Number(value[8]);
}

export function validVat(control: AbstractControl<string>): ValidationErrors | null {
  const value = (control.value ?? '').trim();
  return !value || !VAT_PATTERN.test(value) || isValidVat(value) ? null : { vat: true };
}
