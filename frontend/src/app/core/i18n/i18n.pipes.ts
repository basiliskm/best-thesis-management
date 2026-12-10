import { Pipe, PipeTransform, inject } from '@angular/core';

import { I18nService } from './i18n.service';
import { MessageKey } from './messages.en';

@Pipe({ name: 't', pure: false })
export class TranslatePipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(key: MessageKey | string, params?: Record<string, string | number>): string {
    return this.i18n.t(key, params);
  }
}

@Pipe({ name: 'localName', pure: false })
export class LocalNamePipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(name: string | null | undefined, nameEl?: string | null): string {
    return this.i18n.pick(name ?? '', nameEl);
  }
}

@Pipe({ name: 'gxDate', pure: false })
export class LocalDatePipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(value: string | null | undefined, withTime = false): string {
    return this.i18n.date(value, withTime);
  }
}
