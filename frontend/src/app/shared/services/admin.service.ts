import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { Category } from '../interfaces/category';
import { Company } from '../interfaces/company';
import { Page } from '../interfaces/page';
import { Role, User } from '../interfaces/user';

export interface RecruiterRequest {
  username: string;
  email: string;
  password: string;
  firstname: string;
  lastname: string;
  companyId: number;
}

export interface CompanyRequest {
  name: string;
  description: string | null;
  website: string | null;
}

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  getUsers(role: Role | null, page = 0, size = 20): Observable<Page<User>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (role) {
      params = params.set('role', role);
    }
    return this.http.get<Page<User>>(`${this.apiUrl}/users`, { params });
  }

  createRecruiter(request: RecruiterRequest): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/users/recruiters`, request);
  }

  setActive(uuid: string, active: boolean): Observable<User> {
    return this.http.put<User>(`${this.apiUrl}/users/${uuid}/${active ? 'activate' : 'deactivate'}`, null);
  }

  createCompany(request: CompanyRequest): Observable<Company> {
    return this.http.post<Company>(`${this.apiUrl}/companies`, request);
  }

  createCategory(name: string): Observable<Category> {
    return this.http.post<Category>(`${this.apiUrl}/categories`, { name });
  }
}
