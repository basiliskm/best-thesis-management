import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Category } from '../interfaces/category';
import { CodeListCode, CodeListValue } from '../interfaces/code-list';
import { Company } from '../interfaces/company';

@Injectable({ providedIn: 'root' })
export class LookupService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(`${this.apiUrl}/categories`);
  }

  getCompanies(): Observable<Company[]> {
    return this.http.get<Company[]>(`${this.apiUrl}/companies`);
  }

  getCodeList(code: CodeListCode): Observable<CodeListValue[]> {
    return this.http.get<CodeListValue[]>(`${this.apiUrl}/code-lists/${code}`);
  }
}
