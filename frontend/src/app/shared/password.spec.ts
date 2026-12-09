import { FormControl, FormGroup } from '@angular/forms';

import { PASSWORD_PATTERN, passwordsMatch } from './password';

describe('password rules', () => {
  const group = (password: string, confirmPassword: string) =>
    new FormGroup(
      { password: new FormControl(password), confirmPassword: new FormControl(confirmPassword) },
      { validators: passwordsMatch },
    );

  it('wants the two passwords to be the same', () => {
    expect(group('Secret#123', 'Secret#123').valid).toBe(true);
    expect(group('Secret#123', 'Secret#124').hasError('passwordMismatch')).toBe(true);
  });

  it('leaves an empty confirmation to its own required rule', () => {
    expect(group('Secret#123', '').hasError('passwordMismatch')).toBe(false);
  });

  it('is the same rule as the backend: 8+ characters with a lower, an upper, a digit and a symbol', () => {
    expect(PASSWORD_PATTERN.test('Secret#123')).toBe(true);
    expect(PASSWORD_PATTERN.test('Sec#12a')).toBe(false);
    expect(PASSWORD_PATTERN.test('secret#123')).toBe(false);
    expect(PASSWORD_PATTERN.test('Secret1234')).toBe(false);
  });
});
