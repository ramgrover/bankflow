import { Component, OnInit } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { BankingService } from '../../core/banking.service';
import { AppNotification } from '../../core/models';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [CommonModule, DatePipe],
  template: `
    <h1 class="page-title">Notifications</h1>
    <p class="page-subtitle">
      Generated asynchronously from transfer events on Redis pub/sub — money movement never
      waits for notifications.
    </p>

    <div class="card" style="padding: 0">
      @if (notifications.length > 0) {
        @for (notification of notifications; track notification.id) {
          <div
            style="display: flex; gap: 16px; padding: 18px 22px; border-bottom: 1px solid var(--border); align-items: flex-start"
          >
            <div
              [style.background]="
                notification.type === 'TRANSFER_RECEIVED' ? 'var(--success-soft)' : 'var(--accent-soft)'
              "
              style="width: 40px; height: 40px; border-radius: 10px; display: grid; place-items: center; flex-shrink: 0; font-size: 17px"
            >
              {{ notification.type === 'TRANSFER_RECEIVED' ? '↓' : '↑' }}
            </div>
            <div style="flex: 1">
              <div style="display: flex; justify-content: space-between; gap: 12px">
                <strong>{{ notification.title }}</strong>
                <span style="color: var(--text-muted); font-size: 13px">
                  {{ notification.createdAt | date: 'MMM d, h:mm a' }}
                </span>
              </div>
              <div style="color: var(--text-muted); font-size: 14px; margin-top: 4px">
                {{ notification.message }}
              </div>
            </div>
            @if (!notification.seen) {
              <span class="feature-dot" style="margin-top: 8px"></span>
            }
          </div>
        }
      } @else {
        <div class="empty-state">Nothing here yet — notifications appear after transfers.</div>
      }
    </div>
  `,
})
export class NotificationsComponent implements OnInit {
  notifications: AppNotification[] = [];

  constructor(private banking: BankingService) {}

  ngOnInit(): void {
    this.banking.getNotifications().subscribe((notifications) => {
      this.notifications = notifications;
      if (notifications.some((n) => !n.seen)) {
        this.banking.markNotificationsSeen().subscribe();
      }
    });
  }
}
