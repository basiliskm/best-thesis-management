import { UserSummary } from './user';

export interface PendingCompany {
  id: number;
  name: string;
  vatNumber: string | null;
  city: string | null;
  cityEl: string | null;
  website: string | null;
  created: string;
  requestedBy: UserSummary | null;
}

export interface PendingMember {
  user: UserSummary;
  email: string;
  companyId: number;
  companyName: string;
  created: string;
}

export interface Approvals {
  companies: PendingCompany[];
  members: PendingMember[];
}
