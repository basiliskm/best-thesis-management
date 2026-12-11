import { Component, inject, input } from '@angular/core';

import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { I18nService } from '../../core/i18n/i18n.service';
import { CodeListValue } from '../../shared/interfaces/code-list';
import { TechnologySkill } from '../../shared/interfaces/technology';

// Μόνο για ανάγνωση. Με matches, όσες ταιριάζουν παίρνουν πράσινο και ✓ (όχι μόνο χρώμα).
@Component({
  selector: 'app-technology-badges',
  imports: [TranslatePipe],
  template: `
    <ul class="tech-badges list-unstyled mb-0">
      @for (skill of skills(); track skill.technology.id) {
        <li class="gx-badge" [class.tech-match]="isMatch(skill.technology)">
          @if (isMatch(skill.technology)) {
            <span class="material-symbols-outlined" aria-hidden="true">check</span>
            <span class="visually-hidden">{{ 'technology.match' | t }}:</span>
          }
          {{ name(skill.technology) }}
          @if (skill.level) {
            <span class="tech-level">· {{ skill.level }}{{ minimum() ? '+' : '/10' }}</span>
          }
        </li>
      }
    </ul>
  `,
  styles: `
    .tech-badges {
      display: flex;
      flex-wrap: wrap;
      gap: 0.35rem;
    }

    .tech-level {
      opacity: 0.85;
    }

    .tech-match {
      background: var(--gx-tone-green-bg);
      color: var(--gx-tone-green-fg);
      font-weight: 600;
    }

    .material-symbols-outlined {
      font-size: 0.95rem;
    }
  `,
})
export class TechnologyBadges {
  private readonly i18n = inject(I18nService);

  readonly skills = input.required<TechnologySkill[]>();
  readonly matches = input<readonly number[] | null>(null);
  // Στην αγγελία ο βαθμός είναι ελάχιστος: «6+»· του υποψηφίου «6/10».
  readonly minimum = input(false);

  protected name(value: CodeListValue): string {
    return this.i18n.name(value);
  }

  protected isMatch(value: CodeListValue): boolean {
    return this.matches()?.includes(value.id) ?? false;
  }
}
