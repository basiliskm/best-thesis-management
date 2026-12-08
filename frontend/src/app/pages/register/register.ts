import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { apiErrorBody, apiErrorMessage } from '../../core/http/api-error';
import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { I18nService } from '../../core/i18n/i18n.service';

type RegisterField = 'firstname' | 'lastname' | 'email' | 'password';

export const PASSWORD_PATTERN = /^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&+=]).{8,}$/;

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe],
  templateUrl: './register.html',
})
export class Register {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);

  readonly form = inject(FormBuilder).nonNullable.group({
    firstname: ['', [Validators.required, Validators.maxLength(100)]],
    lastname: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    password: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]],
  });

  readonly submitting = signal(false);
  private readonly error = signal<unknown>(null);
  readonly errorMessage = computed(() => (this.error() ? apiErrorMessage(this.error(), this.i18n) : null));

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    const request = this.form.getRawValue();
    this.auth
      .register(request)
      .pipe(switchMap(() => this.auth.login(request.email, request.password)))
      .subscribe({
        next: () => void this.router.navigate(['/jobs']),
        error: (error: unknown) => {
          this.error.set(error);
          this.markServerErrors(error);
          this.submitting.set(false);
        },
      });
  }

  invalid(name: RegisterField): boolean {
    const control = this.form.controls[name];
    return control.touched && control.invalid;
  }

  private markServerErrors(error: unknown): void {
    const fields = apiErrorBody(error)?.errors ?? {};
    for (const name of Object.keys(fields)) {
      const control = this.form.get(name);
      control?.setErrors({ server: true });
      control?.markAsTouched();
    }
  }
}
