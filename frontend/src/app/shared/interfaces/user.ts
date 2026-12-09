export type Role = 'CANDIDATE' | 'RECRUITER' | 'ADMIN';

export interface User {
  uuid: string;
  username: string;
  email: string;
  firstname: string;
  lastname: string;
  role: Role;
  active: boolean;
  employmentStatus?: string | null;
  jobCategory?: string | null;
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
  jobCategoryId: number;
  language: 'el' | 'en';
}

export interface RegisterRequest extends Omit<SignupRequest, 'language'> {
  password: string;
  confirmPassword: string;
  verificationToken: string;
}

export interface VerificationStarted {
  verificationId: string;
  expiresAt: string;
  resendAfterSeconds: number;
}
