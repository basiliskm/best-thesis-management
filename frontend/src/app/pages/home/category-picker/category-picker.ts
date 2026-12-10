import { Component, computed, input, model } from '@angular/core';

import { TranslatePipe } from '../../../core/i18n/i18n.pipes';
import { Category } from '../../../shared/interfaces/category';
import { categoryIcon } from '../../../shared/category-icons';
import { PlaceId } from '../places';

@Component({
  selector: 'app-category-picker',
  imports: [TranslatePipe],
  templateUrl: './category-picker.html',
  styleUrl: './category-picker.css',
})
export class CategoryPicker {
  readonly categories = input<Category[]>([]);
  readonly place = input<PlaceId | ''>('');
  readonly selected = model<number[]>([]);

  protected readonly icon = categoryIcon;

  protected readonly names = computed(() => {
    const ids = new Set(this.selected());
    return this.categories()
      .filter((category) => ids.has(category.id))
      .map((category) => category.name)
      .join(' · ');
  });

  isOn(id: number): boolean {
    return this.selected().includes(id);
  }

  toggle(id: number): void {
    this.selected.update((ids) => (ids.includes(id) ? ids.filter((other) => other !== id) : [...ids, id]));
  }
}
