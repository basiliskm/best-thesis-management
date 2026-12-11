import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { CompanyProfile, CompanyRecruiter, CompanyRecruiterRequest, CompanyUpdate } from '../interfaces/company';

@Injectable({ providedIn: 'root' })
export class CompanyService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/companies`;

  getProfile(id: number): Observable<CompanyProfile> {
    return this.http.get<CompanyProfile>(`${this.apiUrl}/${id}`);
  }

  uploadLogo(id: number, file: File): Observable<CompanyProfile> {
    const body = new FormData();
    body.append('file', file);
    return this.http.put<CompanyProfile>(`${this.apiUrl}/${id}/logo`, body);
  }

  removeLogo(id: number): Observable<CompanyProfile> {
    return this.http.delete<CompanyProfile>(`${this.apiUrl}/${id}/logo`);
  }

  update(id: number, company: CompanyUpdate): Observable<CompanyProfile> {
    return this.http.put<CompanyProfile>(`${this.apiUrl}/${id}`, company);
  }

  // recruiters της εταιρείας

  getRecruiters(id: number): Observable<CompanyRecruiter[]> {
    return this.http.get<CompanyRecruiter[]>(`${this.apiUrl}/${id}/recruiters`);
  }

  createRecruiter(id: number, request: CompanyRecruiterRequest): Observable<CompanyRecruiter> {
    return this.http.post<CompanyRecruiter>(`${this.apiUrl}/${id}/recruiters`, request);
  }

  setHr(id: number, uuid: string, hr: boolean): Observable<CompanyRecruiter> {
    const url = `${this.apiUrl}/${id}/recruiters/${uuid}/hr`;
    return hr ? this.http.put<CompanyRecruiter>(url, null) : this.http.delete<CompanyRecruiter>(url);
  }
}
