import { Component, OnInit } from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { BankingService } from '../../core/banking.service';
import { Account, Transfer } from '../../core/models';

@Component({
  selector: 'app-transfers',
  standalone: true,
  imports: [CommonModule, CurrencyPipe, DatePipe, ReactiveFormsModule],
  template: `
    <h1 class="page-title">Transfers</h1>
    <p class="page-subtitle">
      Every transfer runs as a saga: debit, credit, and automatic compensation if anything fails
      mid-flight.
    </p>

    <div style="display: grid; grid-template-columns: 380px 1fr; gap: 22px; align-items: start">
      <div class="card">
        <h2 class="section-title" style="margin-top: 0">Send money</h2>

        @if (error) {
          <div class="alert alert-error">{{ error }}</div>
        }
        @if (success) {
          <div class="alert alert-success">{{ success }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="field">
            <label for="fromAccount">From account</label>
            <select id="fromAccount" formControlName="fromAccount">
              @for (account of accounts; track account.id) {
                <option [value]="account.accountNumber">
                  {{ account.type }} · {{ account.accountNumber }} ({{ account.balance | currency }})
                </option>
              }
            </select>
          </div>
          <div class="field">
            <label for="toAccount">To account number</label>
            <input
              id="toAccount"
              type="text"
              formControlName="toAccount"
              placeholder="BF0000000000"
              class="mono"
            />
            @if (invalid('toAccount')) {
              <div class="error">Enter the destination account number.</div>
            }
          </div>
          <div class="field">
            <label for="amount">Amount (USD)</label>
            <input
              id="amount"
              type="number"
              step="0.01"
              min="0.01"
              formControlName="amount"
              placeholder="100.00"
            />
            @if (invalid('amount')) {
              <div class="error">Enter an amount greater than zero.</div>
            }
          </div>
          <div class="field">
            <label for="description">Description (optional)</label>
            <input id="description" type="text" formControlName="description" placeholder="Rent, dinner…" />
          </div>
          <button class="btn btn-primary btn-block" type="submit" [disabled]="loading">
            @if (loading) {
              <span class="spinner"></span>
            }
            Send transfer
          </button>
        </form>
      </div>

      <div class="card" style="padding: 6px 0">
        @if (transfers.length > 0) {
          <table class="table">
            <thead>
              <tr>
                <th>Date</th>
                <th>Reference</th>
                <th>To</th>
                <th>Status</th>
                <th style="text-align: right">Amount</th>
              </tr>
            </thead>
            <tbody>
              @for (transfer of transfers; track transfer.reference) {
                <tr>
                  <td>{{ transfer.createdAt | date: 'MMM d, h:mm a' }}</td>
                  <td class="mono">{{ transfer.reference.slice(0, 12) }}…</td>
                  <td>
                    {{ transfer.recipientName || 'Unknown' }}
                    <div class="mono" style="color: var(--text-muted)">{{ transfer.toAccount }}</div>
                  </td>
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
          <div class="empty-state">No transfers yet — send your first one from the left.</div>
        }
      </div>
    </div>
  `,
})
export class TransfersComponent implements OnInit {
  accounts: Account[] = [];
  transfers: Transfer[] = [];
  loading = false;
  error = '';
  success = '';

  readonly form = this.fb.nonNullable.group({
    fromAccount: ['', Validators.required],
    toAccount: ['', Validators.required],
    amount: [null as number | null, [Validators.required, Validators.min(0.01)]],
    description: [''],
  });

  constructor(
    private fb: FormBuilder,
    private banking: BankingService,
  ) {}

  invalid(control: 'toAccount' | 'amount'): boolean {
    const c = this.form.controls[control];
    return c.invalid && c.touched;
  }

  ngOnInit(): void {
    this.refresh();
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { fromAccount, toAccount, amount, description } = this.form.getRawValue();
    this.loading = true;
    this.error = '';
    this.success = '';
    this.banking.createTransfer(fromAccount, toAccount.trim(), amount!, description).subscribe({
      next: (transfer) => {
        this.loading = false;
        this.success = `Sent $${transfer.amount} to ${transfer.recipientName ?? transfer.toAccount}.`;
        this.form.patchValue({ toAccount: '', amount: null, description: '' });
        this.form.markAsUntouched();
        this.refresh();
      },
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.error = err.error?.message ?? 'Transfer failed — please try again.';
        this.refresh();
      },
    });
  }

  private refresh(): void {
    this.banking.getAccounts().subscribe((accounts) => {
      this.accounts = accounts;
      const current = this.form.controls.fromAccount.value;
      if (!current && accounts.length > 0) {
        this.form.patchValue({ fromAccount: accounts[0].accountNumber });
      }
    });
    this.banking.getTransfers().subscribe((transfers) => (this.transfers = transfers));
  }
}
