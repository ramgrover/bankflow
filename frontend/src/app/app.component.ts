import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { BankingService } from './core/banking.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (auth.isLoggedIn()) {
      <div class="shell">
        <aside class="sidebar">
          <div class="brand">
            <div class="brand-logo">B</div>
            BankFlow
          </div>
          <a class="nav-link" routerLink="/dashboard" routerLinkActive="active">
            <span>◈</span> Dashboard
          </a>
          <a class="nav-link" routerLink="/transfers" routerLinkActive="active">
            <span>⇄</span> Transfers
          </a>
          <a class="nav-link" routerLink="/notifications" routerLinkActive="active">
            <span>◎</span> Notifications
            @if (unseen > 0) {
              <span class="nav-badge">{{ unseen }}</span>
            }
          </a>
          <div class="sidebar-footer">
            <div class="nav-link" style="cursor: default">
              <span>👤</span> {{ auth.user()?.fullName }}
            </div>
            <a class="nav-link" (click)="auth.logout()">
              <span>⎋</span> Sign out
            </a>
          </div>
        </aside>
        <main class="main">
          <router-outlet />
        </main>
      </div>
    } @else {
      <router-outlet />
    }
  `,
})
export class AppComponent {
  unseen = 0;

  constructor(
    public auth: AuthService,
    private banking: BankingService,
    router: Router,
  ) {
    // Refresh the unseen-notification badge on every navigation
    router.events.subscribe(() => {
      if (this.auth.isLoggedIn()) {
        this.banking.getUnseenCount().subscribe({
          next: (res) => (this.unseen = res.count),
          error: () => (this.unseen = 0),
        });
      }
    });
  }
}
