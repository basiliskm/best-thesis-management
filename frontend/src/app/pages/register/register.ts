import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin, switchMap } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { apiErrorBody, apiErrorMessage } from '../../core/http/api-error';
import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { I18nService } from '../../core/i18n/i18n.service';
import { CodeListValue } from '../../shared/interfaces/code-list';
import { LookupService } from '../../shared/services/lookup.service';
import { PASSWORD_PATTERN } from '../../shared/password';
import { USERNAME_PATTERN } from '../../shared/username';

type RegisterField =
  | 'username'
  | 'firstname'
  | 'lastname'
  | 'email'
  | 'password'
  | 'employmentStatusId'
  | 'jobCategoryId';

const SERVER_FIELDS: Record<string, RegisterField> = {
  Username: 'username',
  Email: 'email',
  EmploymentStatus: 'employmentStatusId',
  JobCategory: 'jobCategoryId',
};

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe],
  templateUrl: './register.html',
})
export class Register implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly lookup = inject(LookupService);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);

  readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', [Validators.required, Validators.pattern(USERNAME_PATTERN)]],
    firstname: ['', [Validators.required, Validators.maxLength(100)]],
    lastname: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    password: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]],
    employmentStatusId: [null as number | null, Validators.required],
    jobCategoryId: [null as number | null, Validators.required],
  });

  readonly employmentStatuses = signal<CodeListValue[]>([]);
  readonly jobCategories = signal<CodeListValue[]>([]);

  readonly submitting = signal(false);
  private readonly error = signal<unknown>(null);
  readonly errorMessage = computed(() => (this.error() ? apiErrorMessage(this.error(), this.i18n) : null));

  ngOnInit(): void {
    forkJoin({
      statuses: this.lookup.getCodeList('EMPLOYMENT_STATUS'),
      categories: this.lookup.getCodeList('JOB_CATEGORY'),
    }).subscribe({
      next: ({ statuses, categories }) => {
        this.employmentStatuses.set(statuses);
        this.jobCategories.set(categories);
      },
      error: (error: unknown) => this.error.set(error),
    });
  }

  label(value: CodeListValue): string {
    const key = 'codeList.' + value.ucode;
    return this.i18n.has(key) ? this.i18n.t(key) : value.description;
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    const value = this.form.getRawValue();
    const request = { ...value, employmentStatusId: value.employmentStatusId!, jobCategoryId: value.jobCategoryId! };
    this.auth
      .register(request)
      .pipe(switchMap(() => this.auth.login(request.username, request.password)))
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
    const body = apiErrorBody(error);
    const names = Object.keys(body?.errors ?? {});
    const match = /^(\w+?)(AlreadyExists|InvalidArgument)$/.exec(body?.code ?? '');
    if (match && SERVER_FIELDS[match[1]]) {
      names.push(SERVER_FIELDS[match[1]]);
    }
    for (const name of names) {
      const control = this.form.get(name);
      control?.setErrors({ server: true });
      control?.markAsTouched();
    }
  }
}
