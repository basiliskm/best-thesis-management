import { Component, computed, input, model, inject } from '@angular/core';

import { TranslatePipe, LocalNamePipe } from '../../../core/i18n/i18n.pipes';
import { I18nService } from '../../../core/i18n/i18n.service';
import { Category } from '../../../shared/interfaces/category';
import { categoryIcon } from '../../../shared/category-icons';

@Component({
  selector: 'app-category-picker',
  imports: [TranslatePipe, LocalNamePipe],
  templateUrl: './category-picker.html',
  styleUrl: './category-picker.css',
})
export class CategoryPicker {
  readonly categories = input<Category[]>([]);
  readonly placeLabel = input('');
  readonly selected = model<number[]>([]);

  private readonly i18n = inject(I18nService);

  protected readonly icon = categoryIcon;

  protected readonly names = computed(() => {
    const ids = new Set(this.selected());
    return this.categories()
      .filter((category) => ids.has(category.id))
      .map((category) => this.i18n.pick(category.name, category.nameEl))
      .join(' · ');
  });

  isOn(id: number): boolean {
    return this.selected().includes(id);
  }

  toggle(id: number): void {
    this.selected.update((ids) => (ids.includes(id) ? ids.filter((other) => other !== id) : [...ids, id]));
  }
}
