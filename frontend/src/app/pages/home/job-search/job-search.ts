import { Component, computed, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Params, Router, RouterLink } from '@angular/router';

import { AuthService } from '../../../core/auth/auth.service';
import { TranslatePipe } from '../../../core/i18n/i18n.pipes';
import { I18nService } from '../../../core/i18n/i18n.service';
import { Category } from '../../../shared/interfaces/category';
import { CareerMap } from '../career-map/career-map';
import { categoryIcon } from '../../../shared/category-icons';
import { CategoryPicker } from '../category-picker/category-picker';
import { PLACES, PlaceId } from '../places';

@Component({
  selector: 'app-job-search',
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe, CareerMap, CategoryPicker],
  templateUrl: './job-search.html',
  styleUrl: './job-search.css',
})
export class JobSearch {
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);
  protected readonly auth = inject(AuthService);

  readonly categories = input<Category[]>([]);

  protected readonly places = PLACES;
  protected readonly icon = categoryIcon;

  readonly form = inject(FormBuilder).nonNullable.group({
    q: '',
    where: '' as PlaceId | '',
  });

  readonly picked = signal<number[]>([]);

  readonly pickedCategories = computed(() => {
    const byId = new Map(this.categories().map((category) => [category.id, category]));
    return this.picked()
      .map((id) => byId.get(id))
      .filter((category) => category !== undefined);
  });

  readonly where = toSignal(this.form.controls.where.valueChanges, { initialValue: this.form.controls.where.value });

  readonly goLabel = computed(() => {
    const where = this.where();
    return where ? `home.go.${where}` : 'home.go';
  });

  pick(place: PlaceId): void {
    this.form.controls.where.setValue(this.where() === place ? '' : place);
  }

  unpick(id: number): void {
    this.picked.update((ids) => ids.filter((other) => other !== id));
  }

  search(): void {
    void this.router.navigate(['/jobs'], { queryParams: this.params() });
  }

  params(): Params {
    const { q, where } = this.form.getRawValue();
    const picked = this.picked();
    return {
      q: q.trim() || null,
      categoryId: picked.length ? picked : null,
      location: where && where !== 'remote' ? this.i18n.t(`city.${where}`) : null,
      workMode: where === 'remote' ? 'REMOTE' : null,
    };
  }
}
