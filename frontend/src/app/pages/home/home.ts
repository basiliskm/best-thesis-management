import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { TranslatePipe } from '../../core/i18n/i18n.pipes';
import { Category } from '../../shared/interfaces/category';
import { Company } from '../../shared/interfaces/company';
import { LookupService } from '../../shared/services/lookup.service';

@Component({
  selector: 'app-home',
  imports: [RouterLink, TranslatePipe],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home implements OnInit {
  private readonly lookupService = inject(LookupService);
  protected readonly auth = inject(AuthService);

  readonly categories = signal<Category[]>([]);
  readonly companies = signal<Company[]>([]);
  readonly loading = signal(true);
  readonly backendDown = signal(false);

  ngOnInit(): void {
    forkJoin({
      categories: this.lookupService.getCategories(),
      companies: this.lookupService.getCompanies(),
    }).subscribe({
      next: ({ categories, companies }) => {
        this.categories.set(categories);
        this.companies.set(companies);
        this.loading.set(false);
      },
      error: () => {
        this.backendDown.set(true);
        this.loading.set(false);
      },
    });
  }
}
