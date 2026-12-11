import { AbstractControl, ValidationErrors } from '@angular/forms';

import { todayInGreece } from './today';

export const MIN_AGE = 18;
export const MAX_AGE = 100;

// Ίδιος κανόνας με το User.isOfAllowedAge του backend: 18 έως 100, με «σήμερα» την ημέρα στην Ελλάδα.
export function ageOn(birthDate: string, today: string): number {
  const [by, bm, bd] = birthDate.split('-').map(Number);
  const [ty, tm, td] = today.split('-').map(Number);
  return ty - by - (tm < bm || (tm === bm && td < bd) ? 1 : 0);
}

export function adultBirthDate(control: AbstractControl<string | null>): ValidationErrors | null {
  const value = control.value;
  if (!value) return null;
  const today = todayInGreece();
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value) || value > today) return { birthDate: true };
  const age = ageOn(value, today);
  return age < MIN_AGE || age > MAX_AGE ? { birthDate: true } : null;
}

export function birthDateBounds(today = todayInGreece()): { min: string; max: string } {
  const [y, m, d] = today.split('-');
  return { min: `${Number(y) - MAX_AGE - 1}-${m}-${d}`, max: `${Number(y) - MIN_AGE}-${m}-${d}` };
}
