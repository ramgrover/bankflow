import { Component, OnInit } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { BankingService } from '../../core/banking.service';
import { Account, Transfer } from '../../core/models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, CurrencyPipe, DatePipe, RouterLink],
  template: `
    <h1 class="page-title">Good to see you, {{ firstName }}</h1>
    <p class="page-subtitle">Here's what's happening across your accounts.</p>

    <div class="stat-row">
      <div class="stat-card">
        <div class="stat-label">Total balance</div>
        <div class="stat-value">{{ totalBalance | currency }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Accounts</div>
        <div class="stat-value">{{ accounts.length }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Transfers sent</div>
        <div class="stat-value">{{ transfers.length }}</div>
      </div>
    </div>

    <div class="account-grid">
      @for (account of accounts; track account.id) {
        <div class="account-card" [class]="'account-card ' + account.type.toLowerCase()">
          <div>
            <div class="account-type">{{ account.type }}</div>
            <div class="account-balance">{{ account.balance | currency: account.currency }}</div>
          </div>
          <div class="account-number">{{ account.accountNumber }}</div>
        </div>
      } @empty {
        <div class="card empty-state">No accounts found.</div>
      }
    </div>

    <div style="display: flex; justify-content: space-between; align-items: center">
      <h2 class="section-title">Recent transfers</h2>
      <a routerLink="/transfers" class="btn btn-ghost" style="padding: 8px 16px">New transfer ⇄</a>
    </div>

    <div class="card" style="padding: 6px 0">
      @if (transfers.length > 0) {
        <table class="table">
          <thead>
            <tr>
              <th>Date</th>
              <th>To</th>
              <th>Description</th>
              <th>Status</th>
              <th style="text-align: right">Amount</th>
            </tr>
          </thead>
          <tbody>
            @for (transfer of transfers.slice(0, 5); track transfer.reference) {
              <tr>
                <td>{{ transfer.createdAt | date: 'MMM d, h:mm a' }}</td>
                <td>
                  {{ transfer.recipientName || 'Unknown' }}
                  <div class="mono" style="color: var(--text-muted)">{{ transfer.toAccount }}</div>
                </td>
                <td>{{ transfer.description || '—' }}</td>
                <td>
                  <span class="badge" [class]="'badge ' + transfer.status.toLowerCase()">
                    {{ transfer.status }}
                  </span>
                </td>
                <td style="text-align: right" class="amount-neg">
                  −{{ transfer.amount | currency }}
                </td>
              </tr>
            }
          </tbody>
        </table>
      } @else {
        <div class="empty-state">
          No transfers yet — <a routerLink="/transfers">send your first one</a>.
        </div>
      }
    </div>
  `,
})
export class DashboardComponent implements OnInit {
  accounts: Account[] = [];
  transfers: Transfer[] = [];

  constructor(
    private auth: AuthService,
    private banking: BankingService,
  ) {}

  get firstName(): string {
    return this.auth.user()?.fullName.split(' ')[0] ?? 'there';
  }

  get totalBalance(): number {
    return this.accounts.reduce((sum, account) => sum + Number(account.balance), 0);
  }

  ngOnInit(): void {
    this.banking.getAccounts().subscribe((accounts) => (this.accounts = accounts));
    this.banking.getTransfers().subscribe((transfers) => (this.transfers = transfers));
  }
}
