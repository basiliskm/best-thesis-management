export type Role = 'CANDIDATE' | 'RECRUITER' | 'ADMIN';

export type UserType = Exclude<Role, 'ADMIN'>;

export interface User {
  uuid: string;
  username: string;
  email: string;
  firstname: string;
  lastname: string;
  type: UserType | null;
  admin: boolean;
  active: boolean;
  employmentStatus?: string | null;
  jobCategories?: string[];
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

export interface SignupRequest {
  username: string;
  email: string;
  firstname: string;
  lastname: string;
  employmentStatusId: number;
  jobCategoryIds: number[];
  language: 'el' | 'en';
}

export interface RegisterRequest extends SignupRequest {
  password: string;
  confirmPassword: string;
  verificationToken: string;
}

export interface VerificationStarted {
  verificationId: string;
  expiresAt: string;
  resendAfterSeconds: number;
}
