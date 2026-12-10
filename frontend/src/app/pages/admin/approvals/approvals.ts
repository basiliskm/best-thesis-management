import { Component, computed, inject, output, signal } from '@angular/core';
import { Observable } from 'rxjs';

import { apiErrorMessage } from '../../../core/http/api-error';
import { LocalDatePipe, TranslatePipe } from '../../../core/i18n/i18n.pipes';
import { I18nService } from '../../../core/i18n/i18n.service';
import { MessageKey } from '../../../core/i18n/messages.en';
import { Approvals, PendingCompany, PendingMember } from '../../../shared/interfaces/approval';
import { AdminService } from '../../../shared/services/admin.service';

@Component({
  selector: 'app-approvals',
  imports: [TranslatePipe, LocalDatePipe],
  templateUrl: './approvals.html',
})
export class ApprovalsPanel {
  private readonly adminService = inject(AdminService);
  protected readonly i18n = inject(I18nService);

  readonly pendingCount = output<number>();

  readonly approvals = signal<Approvals | null>(null);
  readonly working = signal(false);
  readonly notice = signal<{ key: MessageKey; params: Record<string, string> } | null>(null);
  private readonly error = signal<unknown>(null);
  readonly errorMessage = computed(() => (this.error() ? apiErrorMessage(this.error(), this.i18n) : null));

  constructor() {
    this.load();
  }

  city(company: PendingCompany): string {
    return company.city ? this.i18n.name({ description: company.city, descriptionEl: company.cityEl }) : '—';
  }

  decideCompany(company: PendingCompany, approve: boolean): void {
    this.run(this.adminService.decideCompany(company.id, approve), {
      key: approve ? 'approvals.companyApproved' : 'approvals.companyRejected',
      params: { name: company.name },
    });
  }

  decideMember(member: PendingMember, approve: boolean): void {
    this.run(this.adminService.decideMember(member.user.uuid, approve), {
      key: approve ? 'approvals.memberApproved' : 'approvals.memberRejected',
      params: { name: member.user.fullName, company: member.companyName },
    });
  }

  private load(): void {
    this.adminService.getApprovals().subscribe({
      next: (approvals) => {
        this.approvals.set(approvals);
        this.pendingCount.emit(approvals.companies.length + approvals.members.length);
      },
      error: (error: unknown) => this.error.set(error),
    });
  }

  private run(request: Observable<void>, notice: { key: MessageKey; params: Record<string, string> }): void {
    this.working.set(true);
    this.notice.set(null);
    this.error.set(null);
    request.subscribe({
      next: () => {
        this.working.set(false);
        this.notice.set(notice);
        this.load();
      },
      error: (error: unknown) => {
        this.working.set(false);
        this.error.set(error);
        this.load();
      },
    });
  }
}
