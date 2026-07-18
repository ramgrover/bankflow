export interface UserProfile {
  id: number;
  fullName: string;
  email: string;
}

export interface Account {
  id: number;
  accountNumber: string;
  type: 'CHECKING' | 'SAVINGS';
  balance: number;
  currency: string;
  userId: number;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  user: UserProfile;
  accounts: Account[];
}

export interface Transfer {
  reference: string;
  fromAccount: string;
  toAccount: string;
  amount: number;
  status: 'COMPLETED' | 'REVERSED' | 'FAILED';
  description: string | null;
  recipientName: string | null;
  failureReason: string | null;
  createdAt: string;
}

export interface AppNotification {
  id: number;
  type: string;
  title: string;
  message: string;
  seen: boolean;
  reference: string | null;
  createdAt: string;
}

export interface ApiError {
  status: number;
  error: string;
  message: string;
  fieldErrors?: Record<string, string>;
}
