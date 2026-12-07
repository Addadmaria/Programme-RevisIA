import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, inject, signal, computed } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { firstValueFrom, catchError, throwError } from 'rxjs';
import { LoginResponse, Role, User } from './models';

interface Session { token: string; user: User; expiresAt: number; }
const SESSION_KEY = 'revisia.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly session = signal<Session | null>(this.restore());
  readonly user = computed(() => this.session()?.user ?? null);
  readonly home = computed(() => this.user()?.role === 'TEACHER' ? '/teacher' : '/student');

  get token(): string | null {
    const value = this.session();
    if (value && value.expiresAt > Date.now()) return value.token;
    if (value) this.clear();
    return null;
  }
  async login(email: string, password: string): Promise<void> {
    const result = await firstValueFrom(this.http.post<LoginResponse>('/api/auth/login', { email, password }));
    const session = { token: result.token, user: result.user, expiresAt: Date.now() + result.expiresIn * 1000 };
    this.session.set(session);
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
    await this.router.navigateByUrl(this.home());
  }
  logout(): void { this.clear(); void this.router.navigateByUrl('/login'); }
  clear(): void { this.session.set(null); sessionStorage.removeItem(SESSION_KEY); }
  private restore(): Session | null {
    try {
      const raw = sessionStorage.getItem(SESSION_KEY);
      if (!raw) return null;
      const value: Session = JSON.parse(raw);
      if (typeof value.token !== 'string' || !value.user?.id || !['TEACHER', 'STUDENT'].includes(value.user.role) || value.expiresAt <= Date.now()) {
        sessionStorage.removeItem(SESSION_KEY); return null;
      }
      return value;
    } catch { sessionStorage.removeItem(SESSION_KEY); return null; }
  }
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const token = auth.token;
  const authenticated = token && (request.url.startsWith('/api/') || request.url === '/graphql');
  return next(authenticated ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request).pipe(
    catchError(error => {
      if (error instanceof HttpErrorResponse && error.status === 401 && request.url !== '/api/auth/login') auth.logout();
      return throwError(() => error);
    })
  );
};

export function roleGuard(role: Role): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.token) return router.createUrlTree(['/login']);
    return auth.user()?.role === role ? true : router.createUrlTree([auth.home()]);
  };
}
