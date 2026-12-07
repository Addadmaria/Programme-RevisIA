import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './auth.service';
import { createSseParser } from './sse-parser.mjs';
import { AttemptResult, Course, Dashboard, Difficulty, PublishedQuiz, Question, Quiz, StudentQuiz } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  courses(): Promise<Course[]> { return firstValueFrom(this.http.get<Course[]>('/api/teacher/courses')); }
  upload(title: string, file: File): Promise<Course> {
    const form = new FormData(); form.append('title', title); form.append('file', file);
    return firstValueFrom(this.http.post<Course>('/api/teacher/courses', form));
  }
  teacherQuizzes(): Promise<Quiz[]> { return firstValueFrom(this.http.get<Quiz[]>('/api/teacher/quizzes')); }
  teacherQuiz(id: string): Promise<Quiz> { return firstValueFrom(this.http.get<Quiz>(`/api/teacher/quizzes/${encodeURIComponent(id)}`)); }
  generate(courseId: string, title: string, difficulty: Difficulty, questionCount: number): Promise<Quiz> {
    return firstValueFrom(this.http.post<Quiz>('/api/teacher/quizzes', { courseId, title, difficulty, questionCount }));
  }
  edit(quizId: string, question: Question): Promise<Quiz> {
    const { prompt, options, correctIndex, explanation } = question;
    return firstValueFrom(this.http.put<Quiz>(`/api/teacher/quizzes/${quizId}/questions/${question.id}`, { prompt, options, correctIndex, explanation }));
  }
  approve(quizId: string, questionId: string): Promise<Quiz> {
    return firstValueFrom(this.http.post<Quiz>(`/api/teacher/quizzes/${quizId}/questions/${questionId}/approve`, {}));
  }
  deleteQuestion(quizId: string, questionId: string): Promise<Quiz> {
    return firstValueFrom(this.http.delete<Quiz>(`/api/teacher/quizzes/${quizId}/questions/${questionId}`));
  }
  publish(id: string): Promise<Quiz> { return firstValueFrom(this.http.post<Quiz>(`/api/teacher/quizzes/${id}/publish`, {})); }
  retry(id: string): Promise<Quiz> { return firstValueFrom(this.http.post<Quiz>(`/api/teacher/quizzes/${id}/retry`, {})); }
  studentQuiz(id: string): Promise<StudentQuiz> { return firstValueFrom(this.http.get<StudentQuiz>(`/api/quizzes/${id}`)); }
  submit(quizId: string, answers: { questionId: string; selectedIndex: number }[]): Promise<AttemptResult> {
    return firstValueFrom(this.http.post<AttemptResult>('/api/attempts', { quizId, answers }));
  }
  attempts(): Promise<AttemptResult[]> { return firstValueFrom(this.http.get<AttemptResult[]>('/api/attempts')); }
  attempt(id: string): Promise<AttemptResult> { return firstValueFrom(this.http.get<AttemptResult>(`/api/attempts/${id}`)); }
  async catalogue(): Promise<PublishedQuiz[]> {
    const data = await this.graphql<{ publishedQuizzes: PublishedQuiz[] }>('query { publishedQuizzes { id title difficulty questionCount publishedAt } }');
    return data.publishedQuizzes;
  }
  async dashboard(quizId: string): Promise<Dashboard> {
    const data = await this.graphql<{ dashboard: Dashboard }>('query Dashboard($quizId: ID!) { dashboard(quizId: $quizId) { quizId title attempts average mostMissed { questionId prompt wrong total rate } } }', { quizId });
    return data.dashboard;
  }
  private async graphql<T>(query: string, variables: Record<string, unknown> = {}): Promise<T> {
    const result = await firstValueFrom(this.http.post<{ data?: T; errors?: { message: string }[] }>('/graphql', { query, variables }));
    if (result.errors?.length) throw new Error(result.errors.map(e => e.message).join(' '));
    if (!result.data) throw new Error('La réponse reçue est incomplète.');
    return result.data;
  }
  async explanation(attemptId: string, questionId: string, onToken: (token: string) => void, signal: AbortSignal): Promise<void> {
    const token = this.auth.token;
    if (!token) { this.auth.logout(); throw new Error('Votre session a expiré. Reconnectez-vous.'); }
    const response = await fetch(`/api/attempts/${attemptId}/questions/${questionId}/explanation`, {
      headers: { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' }, signal
    });
    if (response.status === 401) this.auth.logout();
    if (!response.ok || !response.body) throw new Error('Impossible de charger cette explication. Réessayez.');
    let completed = false;
    const parser = createSseParser((event: { event: string; data: string }) => {
      if (event.event === 'done') { completed = true; return; }
      if (event.event === 'token') {
        const payload: { token?: string } = JSON.parse(event.data);
        if (typeof payload.token === 'string') onToken(payload.token);
      }
    });
    const reader = response.body.getReader(); const decoder = new TextDecoder();
    try {
      while (true) {
        const part = await reader.read();
        if (part.done) break;
        parser.feed(decoder.decode(part.value, { stream: true }));
        if (completed) { await reader.cancel(); break; }
      }
      parser.feed(decoder.decode()); parser.finish();
      if (!completed) throw new Error('La connexion a été interrompue. Relancez l’explication.');
    } finally { reader.releaseLock(); }
  }
}

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) return 'Le serveur est injoignable. Vérifiez que les services sont démarrés.';
    if (error.status === 401) return 'Identifiants incorrects ou session expirée.';
    const body = error.error as { message?: string; detail?: string } | null;
    return body?.message || body?.detail || `La demande a échoué (code ${error.status}).`;
  }
  return error instanceof Error ? error.message : 'Une erreur est survenue. Réessayez.';
}
