import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Account, AppNotification, Transfer } from './models';

@Injectable({ providedIn: 'root' })
export class BankingService {
  constructor(private http: HttpClient) {}

  getAccounts() {
    return this.http.get<Account[]>('/api/accounts');
  }

  getTransfers() {
    return this.http.get<Transfer[]>('/api/transfers');
  }

  createTransfer(fromAccount: string, toAccount: string, amount: number, description: string) {
    return this.http.post<Transfer>('/api/transfers', {
      fromAccount,
      toAccount,
      amount,
      description,
    });
  }

  getNotifications() {
    return this.http.get<AppNotification[]>('/api/notifications');
  }

  getUnseenCount() {
    return this.http.get<{ count: number }>('/api/notifications/unseen-count');
  }

  markNotificationsSeen() {
    return this.http.post<void>('/api/notifications/mark-seen', {});
  }
}
