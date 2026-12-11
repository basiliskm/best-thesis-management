import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, ParamMap, Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';
import { apiErrorMessage } from '../../core/http/api-error';
import { LocalDatePipe, TranslatePipe, LocalNamePipe } from '../../core/i18n/i18n.pipes';
import { I18nService } from '../../core/i18n/i18n.service';
import { Category } from '../../shared/interfaces/category';
import { CodeListValue } from '../../shared/interfaces/code-list';
import { matchingIds } from '../../shared/interfaces/technology';
import { TechnologyBadges } from '../../components/technology-badges/technology-badges';
import { EMPLOYMENT_TYPES, EmploymentType, Job, JobFilters, WORK_MODES, WorkMode } from '../../shared/interfaces/job';
import { Page } from '../../shared/interfaces/page';
import { JobService } from '../../shared/services/job.service';
import { SalaryService } from '../../shared/services/salary.service';
import { SalaryNet } from '../../shared/interfaces/salary';
import { NetSalary } from '../../components/net-salary/net-salary';
import { LookupService } from '../../shared/services/lookup.service';

@Component({
  selector: 'app-job-list',
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe, LocalNamePipe, LocalDatePipe, TechnologyBadges, NetSalary],
  templateUrl: './job-list.html',
  styleUrl: './job-list.css',
})
export class JobList {
  private readonly jobService = inject(JobService);
  private readonly lookupService = inject(LookupService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  protected readonly auth = inject(AuthService);
  protected readonly i18n = inject(I18nService);

  protected readonly workModes = WORK_MODES;
  protected readonly employmentTypes = EMPLOYMENT_TYPES;

  readonly form = inject(FormBuilder).nonNullable.group({
    q: '',
    categoryIds: [[] as number[]],
    technologyIds: [[] as number[]],
    workMode: '',
    employmentType: '',
    location: '',
    mine: false,
  });

  readonly categories = signal<Category[]>([]);
  private readonly technologies = signal<CodeListValue[]>([]);
  private readonly technologyGroupValues = signal<CodeListValue[]>([]);
  readonly technologyGroups = computed(() =>
    this.technologyGroupValues()
      .map((group) => ({
        id: group.id,
        name: this.i18n.name(group),
        items: this.technologies().filter((value) => value.groupId === group.id),
      }))
      .filter((group) => group.items.length > 0),
  );
  readonly myTechnologyIds = computed(() => (this.auth.user()?.technologies ?? []).map((skill) => skill.technology.id));
  readonly results = signal<Page<Job> | null>(null);
  readonly nets = signal<SalaryNet[]>([]);
  private readonly salaryService = inject(SalaryService);
  readonly loading = signal(true);
  private readonly error = signal<unknown>(null);
  readonly errorMessage = computed(() => (this.error() ? apiErrorMessage(this.error(), this.i18n) : null));
  private pageNumber = 0;

  constructor() {
    this.lookupService.getCategories().subscribe({
      next: (categories) => this.categories.set(categories),
      error: () => this.categories.set([]),
    });
    this.lookupService.getCodeList('TECHNOLOGY').subscribe({ next: (values) => this.technologies.set(values) });
    this.lookupService.getCodeList('TECH_GROUP').subscribe({ next: (values) => this.technologyGroupValues.set(values) });
    this.route.queryParamMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      this.readParams(params);
      this.load();
    });
  }

  search(): void {
    this.navigate(0);
  }

  clear(): void {
    this.form.reset();
    this.navigate(0);
  }

  goTo(page: number): void {
    this.navigate(page);
  }

  isPicked(id: number): boolean {
    return this.form.controls.categoryIds.value.includes(id);
  }

  toggleCategory(id: number): void {
    const ids = this.form.controls.categoryIds.value;
    this.form.controls.categoryIds.setValue(ids.includes(id) ? ids.filter((other) => other !== id) : [...ids, id]);
  }

  matches(job: Job): number[] | null {
    const me = this.auth.user();
    return me?.type === 'CANDIDATE' ? matchingIds(job.technologies, me.technologies ?? []) : null;
  }

  technologyName(id: number): string {
    const value = this.technologies().find((other) => other.id === id);
    return value ? this.i18n.name(value) : `#${id}`;
  }

  isTechnologyPicked(id: number): boolean {
    return this.form.controls.technologyIds.value.includes(id);
  }

  addTechnology(event: Event): void {
    const select = event.target as HTMLSelectElement;
    const id = Number(select.value);
    select.value = '';
    if (id && !this.isTechnologyPicked(id)) {
      this.form.controls.technologyIds.setValue([...this.form.controls.technologyIds.value, id]);
    }
  }

  removeTechnology(id: number): void {
    this.form.controls.technologyIds.setValue(this.form.controls.technologyIds.value.filter((other) => other !== id));
  }

  // Ο υποψήφιος γεμίζει το φίλτρο με όσες έχει δηλώσει στον λογαριασμό του.
  useMyTechnologies(): void {
    this.form.controls.technologyIds.setValue(this.myTechnologyIds());
    this.search();
  }

  private readParams(params: ParamMap): void {
    this.form.setValue({
      q: params.get('q') ?? '',
      categoryIds: params
        .getAll('categoryId')
        .map(Number)
        .filter((id) => Number.isInteger(id) && id > 0),
      technologyIds: params
        .getAll('technologyId')
        .map(Number)
        .filter((id) => Number.isInteger(id) && id > 0),
      workMode: params.get('workMode') ?? '',
      employmentType: params.get('employmentType') ?? '',
      location: params.get('location') ?? '',
      mine: params.get('mine') === 'true',
    });
    this.pageNumber = Math.max(0, Number(params.get('page')) || 0);
  }

  private navigate(page: number): void {
    const value = this.form.getRawValue();
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        q: value.q.trim() || null,
        categoryId: value.categoryIds.length ? value.categoryIds : null,
        technologyId: value.technologyIds.length ? value.technologyIds : null,
        workMode: value.workMode || null,
        employmentType: value.employmentType || null,
        location: value.location.trim() || null,
        mine: value.mine || null,
        page: page || null,
      },
    });
  }

  private load(): void {
    const value = this.form.getRawValue();
    const filters: JobFilters = {
      q: value.q || undefined,
      categoryId: value.categoryIds.length ? value.categoryIds : undefined,
      technologyId: value.technologyIds.length ? value.technologyIds : undefined,
      workMode: (value.workMode || undefined) as WorkMode | undefined,
      employmentType: (value.employmentType || undefined) as EmploymentType | undefined,
      location: value.location || undefined,
      mine: value.mine || undefined,
    };
    this.loading.set(true);
    this.error.set(null);
    this.jobService.getJobs(filters, this.pageNumber).subscribe({
      next: (page) => {
        this.results.set(page);
        this.loading.set(false);
        this.salaryService
          .estimateNet(page.content.flatMap((job) => [job.salaryMin, job.salaryMax]))
          .subscribe({ next: (nets) => this.nets.set(nets), error: () => this.nets.set([]) });
      },
      error: (error: unknown) => {
        this.error.set(error);
        this.loading.set(false);
      },
    });
  }
}
