import { Component, forwardRef, input, signal } from '@angular/core';
import {
  AbstractControl,
  ControlValueAccessor,
  NG_VALIDATORS,
  NG_VALUE_ACCESSOR,
  ValidationErrors,
  Validator,
} from '@angular/forms';

import { TranslatePipe } from '../../core/i18n/i18n.pipes';

// Το type="date" δείχνει την ημερομηνία όπως θέλει ο browser (σε αγγλικό, μμ/ηη/εεεε).
// Εδώ γράφεται πάντα ηη/μμ/εεεε, και η φόρμα κρατά yyyy-mm-dd όπως πριν.
export function parseDate(text: string): string | null {
  const match = /^(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})$/.exec(text.trim());
  if (!match) return null;
  const [day, month, year] = [Number(match[1]), Number(match[2]), Number(match[3])];
  const date = new Date(Date.UTC(year, month - 1, day));
  if (date.getUTCFullYear() !== year || date.getUTCMonth() !== month - 1 || date.getUTCDate() !== day) return null;
  return `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function showDate(iso: string | null | undefined): string {
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso ?? '');
  return match ? `${match[3]}/${match[2]}/${match[1]}` : '';
}

@Component({
  selector: 'app-date-input',
  imports: [TranslatePipe],
  host: { '[class.is-invalid]': 'invalid()' },
  providers: [
    { provide: NG_VALUE_ACCESSOR, useExisting: forwardRef(() => DateInput), multi: true },
    { provide: NG_VALIDATORS, useExisting: forwardRef(() => DateInput), multi: true },
  ],
  template: `
    <div class="input-group">
      <input type="text" class="form-control" inputmode="numeric" maxlength="10" [id]="inputId()"
             [class.is-invalid]="invalid()" [attr.autocomplete]="autocomplete()" [placeholder]="'date.placeholder' | t"
             [value]="text()" [disabled]="disabled()" (input)="typed($event)" (blur)="onTouched()" />
      <button type="button" class="btn btn-outline-secondary" [disabled]="disabled()" (click)="open(picker)"
              [attr.aria-label]="'date.pick' | t" [title]="'date.pick' | t">
        <span class="material-symbols-outlined" aria-hidden="true">calendar_month</span>
      </button>
      <input #picker type="date" class="date-native" tabindex="-1" aria-hidden="true"
             [min]="min()" [max]="max()" [value]="iso()" (change)="picked($event)" />
    </div>
  `,
  styles: `
    :host {
      display: block;
    }

    .input-group {
      position: relative;
    }

    .date-native {
      position: absolute;
      right: 0;
      bottom: 0;
      width: 1px;
      height: 1px;
      opacity: 0;
      pointer-events: none;
    }

    .material-symbols-outlined {
      font-size: 1.15rem;
      vertical-align: middle;
    }
  `,
})
export class DateInput implements ControlValueAccessor, Validator {
  readonly inputId = input.required<string>();
  readonly min = input<string | null>(null);
  readonly max = input<string | null>(null);
  readonly invalid = input(false);
  readonly autocomplete = input<string | null>(null);

  protected readonly text = signal('');
  protected readonly iso = signal<string | null>(null);
  protected readonly disabled = signal(false);

  private onChange: (value: string | null) => void = () => {};
  protected onTouched: () => void = () => {};

  writeValue(value: string | null): void {
    this.iso.set(value || null);
    this.text.set(showDate(value));
  }

  registerOnChange(fn: (value: string | null) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(disabled: boolean): void {
    this.disabled.set(disabled);
  }

  // Κείμενο που δεν είναι ημερομηνία δίνει κενή τιμή και το σφάλμα dateFormat.
  validate(_control: AbstractControl): ValidationErrors | null {
    return this.text().trim() && !this.iso() ? { dateFormat: true } : null;
  }

  protected typed(event: Event): void {
    this.text.set((event.target as HTMLInputElement).value);
    this.iso.set(parseDate(this.text()));
    this.onChange(this.iso());
  }

  protected picked(event: Event): void {
    const value = (event.target as HTMLInputElement).value || null;
    this.writeValue(value);
    this.onChange(value);
    this.onTouched();
  }

  protected open(picker: HTMLInputElement): void {
    try {
      picker.showPicker();
    } catch {
      picker.focus();
    }
  }
}
