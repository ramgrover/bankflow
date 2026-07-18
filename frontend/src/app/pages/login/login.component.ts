import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <div class="auth-wrap">
      <section class="auth-hero">
        <div class="brand">
          <div class="brand-logo">B</div>
          BankFlow
        </div>
        <h1>Banking built on <span>microservices</span>, end to end.</h1>
        <p>
          Accounts, transfers and notifications running as independent Spring Boot services
          behind a JWT-secured API gateway — with an Angular experience on top.
        </p>
        <div class="feature-list">
          <div class="feature-item">
            <span class="feature-dot"></span> Fault-tolerant transfers with saga compensation
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span> Circuit breakers, retries &amp; service discovery
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span> Redis-backed caching and event streaming
          </div>
        </div>
      </section>
      <section class="auth-panel">
        <div class="auth-card">
          <h2>Welcome back</h2>
          <p class="hint">Sign in to manage your accounts.</p>

          @if (error) {
            <div class="alert alert-error">{{ error }}</div>
          }

          <form [formGroup]="form" (ngSubmit)="submit()">
            <div class="field">
              <label for="email">Email</label>
              <input id="email" type="email" formControlName="email" placeholder="you@example.com" />
              @if (invalid('email')) {
                <div class="error">Enter a valid email address.</div>
              }
            </div>
            <div class="field">
              <label for="password">Password</label>
              <input id="password" type="password" formControlName="password" placeholder="••••••••" />
              @if (invalid('password')) {
                <div class="error">Password is required.</div>
              }
            </div>
            <button class="btn btn-primary btn-block" type="submit" [disabled]="loading">
              @if (loading) {
                <span class="spinner"></span>
              }
              Sign in
            </button>
          </form>

          <p class="hint" style="margin-top: 22px">
            New to BankFlow? <a routerLink="/register">Create an account</a>
          </p>
        </div>
      </section>
    </div>
  `,
})
export class LoginComponent {
  loading = false;
  error = '';

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router,
  ) {}

  invalid(control: 'email' | 'password'): boolean {
    const c = this.form.controls[control];
    return c.invalid && c.touched;
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading = true;
    this.error = '';
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => this.router.navigate(['/dashboard']),
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.error = err.error?.message ?? 'Could not sign in — is the backend running?';
      },
    });
  }
}
