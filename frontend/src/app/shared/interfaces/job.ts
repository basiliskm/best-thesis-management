import { ApplicationStatus } from './application';
import { UserSummary } from './user';

export type WorkMode = 'ON_SITE' | 'HYBRID' | 'REMOTE';
export type EmploymentType = 'FULL_TIME' | 'PART_TIME' | 'INTERNSHIP';
export type JobStatus = 'DRAFT' | 'OPEN' | 'FILLED' | 'CLOSED';

export const WORK_MODES: WorkMode[] = ['ON_SITE', 'HYBRID', 'REMOTE'];
export const EMPLOYMENT_TYPES: EmploymentType[] = ['FULL_TIME', 'PART_TIME', 'INTERNSHIP'];

export interface Job {
  uuid: string;
  title: string;
  description: string;
  companyId: number;
  companyName: string;
  categoryId: number;
  categoryName: string;
  categoryNameEl: string | null;
  location: string | null;
  workMode: WorkMode;
  employmentType: EmploymentType;
  salaryMin: number | null;
  salaryMax: number | null;
  openings: number;
  applicationDeadline: string | null;
  status: JobStatus;
  acceptingApplications: boolean;
  managedByYou: boolean;
  createdBy: UserSummary | null;
  createdAt: string;
  myApplication: { uuid: string; status: ApplicationStatus } | null;
}

export interface JobFilters {
  q?: string;
  categoryId?: number[];
  workMode?: WorkMode;
  employmentType?: EmploymentType;
  location?: string;
  mine?: boolean;
}

export interface JobForm {
  title: string;
  description: string;
  categoryId: number;
  location: string | null;
  workMode: WorkMode;
  employmentType: EmploymentType;
  salaryMin: number | null;
  salaryMax: number | null;
  openings: number;
  applicationDeadline: string | null;
}
