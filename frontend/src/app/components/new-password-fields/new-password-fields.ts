import { Component, input } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';

import { TranslatePipe } from '../../core/i18n/i18n.pipes';

export type NewPasswordGroup = FormGroup<{
  password: FormControl<string>;
  confirmPassword: FormControl<string>;
}>;

@Component({
  selector: 'app-new-password-fields',
  imports: [ReactiveFormsModule, TranslatePipe],
  templateUrl: './new-password-fields.html',
})
export class NewPasswordFields {
  readonly group = input.required<NewPasswordGroup>();
  readonly passwordLabel = input('register.password');
  readonly confirmLabel = input('register.confirmPassword');

  passwordInvalid(): boolean {
    const control = this.group().controls.password;
    return control.touched && control.invalid;
  }

  confirmInvalid(): boolean {
    const control = this.group().controls.confirmPassword;
    return control.touched && (control.invalid || this.group().hasError('passwordMismatch'));
  }
}
