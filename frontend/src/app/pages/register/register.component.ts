import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <div class="auth-wrap">
      <section class="auth-hero">
        <div class="brand">
          <div class="brand-logo">B</div>
          BankFlow
        </div>
        <h1>Open your account in <span>seconds</span>.</h1>
        <p>
          Registration instantly provisions a checking and a savings account — pre-funded with
          demo balances so you can try transfers right away.
        </p>
        <div class="feature-list">
          <div class="feature-item">
            <span class="feature-dot"></span> $5,000 demo checking balance
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span> $15,000 demo savings balance
          </div>
          <div class="feature-item">
            <span class="feature-dot"></span> BCrypt-hashed credentials, JWT sessions
          </div>
        </div>
      </section>
      <section class="auth-panel">
        <div class="auth-card">
          <h2>Create your account</h2>
          <p class="hint">A minute from now you'll be moving money.</p>

          @if (error) {
            <div class="alert alert-error">{{ error }}</div>
          }

          <form [formGroup]="form" (ngSubmit)="submit()">
            <div class="field">
              <label for="fullName">Full name</label>
              <input id="fullName" type="text" formControlName="fullName" placeholder="Jane Doe" />
              @if (invalid('fullName')) {
                <div class="error">Your full name is required.</div>
              }
            </div>
            <div class="field">
              <label for="email">Email</label>
              <input id="email" type="email" formControlName="email" placeholder="you@example.com" />
              @if (invalid('email')) {
                <div class="error">Enter a valid email address.</div>
              }
            </div>
            <div class="field">
              <label for="password">Password</label>
              <input
                id="password"
                type="password"
                formControlName="password"
                placeholder="At least 8 characters"
              />
              @if (invalid('password')) {
                <div class="error">Use at least 8 characters.</div>
              }
            </div>
            <button class="btn btn-primary btn-block" type="submit" [disabled]="loading">
              @if (loading) {
                <span class="spinner"></span>
              }
              Open my account
            </button>
          </form>

          <p class="hint" style="margin-top: 22px">
            Already have an account? <a routerLink="/login">Sign in</a>
          </p>
        </div>
      </section>
    </div>
  `,
})
export class RegisterComponent {
  loading = false;
  error = '';

  readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.minLength(2)]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
  });

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router,
  ) {}

  invalid(control: 'fullName' | 'email' | 'password'): boolean {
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
    const { fullName, email, password } = this.form.getRawValue();
    this.auth.register(fullName, email, password).subscribe({
      next: () => this.router.navigate(['/dashboard']),
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.error = err.error?.message ?? 'Registration failed — is the backend running?';
      },
    });
  }
}
