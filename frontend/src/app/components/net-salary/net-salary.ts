import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';

import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { I18nService } from '../../core/i18n/i18n.service';
import { SalaryNet } from '../../shared/interfaces/salary';

// «≈ καθαρά τον μήνα» κάτω από τον μικτό ετήσιο μισθό μιας αγγελίας, με σύνδεσμο στον υπολογιστή.
@Component({
  selector: 'app-net-salary',
  imports: [RouterLink, TranslatePipe],
  template: `
    @if (text(); as text) {
      <a class="net-salary" routerLink="/salary"
         [queryParams]="{ amount: link(), basis: 'GROSS', period: 'ANNUAL' }"
         [title]="'salaryCalc.estimateHint' | t">
        <span class="material-symbols-outlined" aria-hidden="true">calculate</span>{{ text }}
      </a>
    }
  `,
  styles: `
    .net-salary {
      display: inline-flex;
      align-items: center;
      gap: 0.25rem;
      font-size: 0.875rem;
      color: var(--gx-muted);
      text-decoration: none;
    }
    .net-salary:hover,
    .net-salary:focus-visible {
      color: var(--gx-text-primary-hover);
      text-decoration: underline;
    }
    .material-symbols-outlined {
      font-size: 1rem;
    }
  `,
})
export class NetSalary {
  private readonly i18n = inject(I18nService);

  readonly min = input<number | null>(null);
  readonly max = input<number | null>(null);
  readonly nets = input<SalaryNet[]>([]);

  readonly link = computed(() => this.min() ?? this.max());

  readonly text = computed(() => {
    const net = (gross: number | null) =>
      gross == null ? null : (this.nets().find((n) => n.grossAnnual === gross)?.netPerPayment ?? null);
    const [low, high] = [net(this.min()), net(this.max())];
    if (low != null && high != null && low !== high) {
      return this.i18n.t('salaryCalc.estimateRange', { min: this.i18n.money(low), max: this.i18n.money(high) });
    }
    const one = low ?? high;
    return one == null ? null : this.i18n.t('salaryCalc.estimate', { amount: this.i18n.money(one) });
  });
}
