export type Role = 'CANDIDATE' | 'RECRUITER' | 'ADMIN';

export interface User {
  uuid: string;
  email: string;
  firstname: string;
  lastname: string;
  role: Role;
  active: boolean;
}

export interface UserSummary {
  uuid: string;
  fullName: string;
}

export interface AuthResponse {
  token: string;
  expiresIn: number;
  user: User;
}

export interface RegisterRequest {
  email: string;
  password: string;
  firstname: string;
  lastname: string;
}
