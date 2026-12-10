import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin, switchMap } from 'rxjs';

import { CategoryChoice, CategoryOption } from '../../components/category-choice/category-choice';
import { ImageUpload } from '../../components/image-upload/image-upload';
import { NewPasswordFields } from '../../components/new-password-fields/new-password-fields';
import { EmailVerification } from '../../components/verification-dialog/email-verification';
import { AuthService } from '../../core/auth/auth.service';
import { apiErrorBody, apiErrorMessage } from '../../core/http/api-error';
import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { I18nService } from '../../core/i18n/i18n.service';
import { CodeListValue } from '../../shared/interfaces/code-list';
import { LookupService } from '../../shared/services/lookup.service';
import { PASSWORD_PATTERN, passwordsMatch } from '../../shared/password';

const MAX_CATEGORIES = 3;

type Done = 'profile' | 'email' | 'password' | null;

@Component({
  selector: 'app-account',
  imports: [ReactiveFormsModule, TranslatePipe, CategoryChoice, ImageUpload, NewPasswordFields],
  providers: [EmailVerification],
  templateUrl: './account.html',
  styleUrl: './account.css',
})
export class AccountPage {
  protected readonly auth = inject(AuthService);
  private readonly lookup = inject(LookupService);
  private readonly verification = inject(EmailVerification);
  protected readonly i18n = inject(I18nService);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly maxCategories = MAX_CATEGORIES;
  readonly user = this.auth.user;
  readonly candidate = computed(() => this.user()?.type === 'CANDIDATE');
  readonly initials = computed(() => {
    const user = this.user();
    return user ? (user.firstname.charAt(0) + user.lastname.charAt(0)).toLocaleUpperCase() : '';
  });

  readonly statuses = signal<CodeListValue[]>([]);
  private readonly categories = signal<CodeListValue[]>([]);
  readonly categoryOptions = computed<CategoryOption[]>(() =>
    this.categories().map((value) => ({ id: value.id, label: this.i18n.name(value), icon: value.icon })),
  );

  readonly done = signal<Done>(null);
  readonly busy = signal<'profile' | 'email' | 'password' | 'avatar' | null>(null);
  private readonly errors = signal<Partial<Record<'profile' | 'email' | 'password' | 'avatar', unknown>>>({});

  readonly profile = this.fb.group({
    firstname: ['', [Validators.required, Validators.maxLength(100)]],
    lastname: ['', [Validators.required, Validators.maxLength(100)]],
    employmentStatusId: [null as number | null],
    jobCategoryIds: [[] as number[]],
  });

  readonly emailForm = this.fb.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
  });
  readonly email = this.emailForm.controls.email;
  private readonly emailValue = toSignal(this.email.valueChanges, { initialValue: '' });
  readonly sameEmail = computed(() => this.emailValue().trim().toLowerCase() === this.user()?.email);

  readonly password = this.fb.group({
    currentPassword: ['', Validators.required],
    next: this.fb.group(
      {
        password: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]],
        confirmPassword: ['', Validators.required],
      },
      { validators: passwordsMatch },
    ),
  });

  constructor() {
    const user = this.user();
    if (user) {
      this.profile.patchValue({ firstname: user.firstname, lastname: user.lastname });
      this.email.setValue(user.email);
    }
    if (!this.candidate()) {
      return;
    }
    forkJoin({
      statuses: this.lookup.getCodeList('EMPLOYMENT_STATUS'),
      categories: this.lookup.getCodeList('JOB_CATEGORY'),
    }).subscribe({
      next: ({ statuses, categories }) => {
        this.statuses.set(statuses);
        this.categories.set(categories);
        const current = this.user();
        if (current) {
          this.profile.patchValue({
            employmentStatusId: statuses.find((value) => value.ucode === current.employmentStatus)?.id ?? null,
            jobCategoryIds: categories
              .filter((value) => current.jobCategories?.includes(value.ucode))
              .map((value) => value.id),
          });
        }
      },
      error: (error: unknown) => this.fail('profile', error),
    });
  }

  error(part: 'profile' | 'email' | 'password' | 'avatar'): string | null {
    const error = this.errors()[part];
    return error ? apiErrorMessage(error, this.i18n) : null;
  }

  invalid(control: { touched: boolean; invalid: boolean }): boolean {
    return control.touched && control.invalid;
  }

  name(value: CodeListValue): string {
    return this.i18n.name(value);
  }

  categoriesInvalid(): boolean {
    const control = this.profile.controls.jobCategoryIds;
    return this.candidate() && control.touched && (control.value.length === 0 || control.value.length > MAX_CATEGORIES);
  }

  uploadAvatar(file: File): void {
    this.start('avatar');
    this.auth.uploadAvatar(file).subscribe({ next: () => this.busy.set(null), error: (e: unknown) => this.fail('avatar', e) });
  }

  removeAvatar(): void {
    this.start('avatar');
    this.auth.removeAvatar().subscribe({ next: () => this.busy.set(null), error: (e: unknown) => this.fail('avatar', e) });
  }

  saveProfile(): void {
    const value = this.profile.getRawValue();
    const statusMissing = this.candidate() && value.employmentStatusId === null;
    if (this.profile.invalid || statusMissing || (this.candidate() && value.jobCategoryIds.length === 0)) {
      this.profile.markAllAsTouched();
      return;
    }
    this.start('profile');
    this.auth
      .updateAccount({
        firstname: value.firstname.trim(),
        lastname: value.lastname.trim(),
        employmentStatusId: this.candidate() ? value.employmentStatusId : null,
        jobCategoryIds: this.candidate() ? value.jobCategoryIds : [],
      })
      .subscribe({
        next: () => this.finish('profile'),
        error: (error: unknown) => {
          this.fail('profile', error);
          for (const field of Object.keys(apiErrorBody(error)?.errors ?? {})) {
            this.profile.get(field)?.setErrors({ server: true });
          }
        },
      });
  }

  changeEmail(): void {
    const address = this.email.value.trim();
    if (this.email.invalid) {
      this.email.markAsTouched();
      return;
    }
    if (this.sameEmail()) {
      return;
    }
    this.start('email');
    this.verification
      .verify(address, 'signup', () => this.auth.requestEmailChangeCode(address, this.i18n.lang()))
      .pipe(switchMap((token) => this.auth.changeEmail(token)))
      .subscribe({
        next: () => this.finish('email'),
        error: (error: unknown) => this.fail('email', error),
        complete: () => this.busy.update((part) => (part === 'email' ? null : part)),
      });
  }

  changePassword(): void {
    if (this.password.invalid) {
      this.password.markAllAsTouched();
      return;
    }
    const value = this.password.getRawValue();
    this.start('password');
    this.auth.changePassword(value.currentPassword, value.next.password, value.next.confirmPassword).subscribe({
      next: () => {
        this.password.reset();
        this.finish('password');
      },
      error: (error: unknown) => {
        // Ο λάθος τωρινός κωδικός φαίνεται μόνο κάτω από το πεδίο του.
        if (apiErrorBody(error)?.code === 'CurrentPasswordInvalidArgument') {
          this.busy.set(null);
          this.password.controls.currentPassword.setErrors({ server: true });
          this.password.controls.currentPassword.markAsTouched();
        } else {
          this.fail('password', error);
        }
      },
    });
  }

  private start(part: 'profile' | 'email' | 'password' | 'avatar'): void {
    this.busy.set(part);
    this.done.set(null);
    this.errors.update((errors) => ({ ...errors, [part]: null }));
  }

  private finish(part: Exclude<Done, null>): void {
    this.busy.set(null);
    this.done.set(part);
  }

  private fail(part: 'profile' | 'email' | 'password' | 'avatar', error: unknown): void {
    this.busy.set(null);
    this.errors.update((errors) => ({ ...errors, [part]: error }));
  }
}
