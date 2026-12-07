import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AttemptResult } from '../core/models';
import { NoticeComponent } from '../shared/notice.component';
interface Explanation { text: string; loading: boolean; error: string; }
@Component({
  selector: 'app-result', standalone: true, imports: [RouterLink, DecimalPipe, NoticeComponent],
  template: `
    <a class="back-link" routerLink="/student">← Mes révisions</a><app-notice [text]="error()" kind="error" />
    @if (result(); as attempt) {
      <section class="result-hero"><div><p class="eyebrow">Votre bilan</p><h1>{{ attempt.title }}</h1><p>{{ attempt.score }} bonne(s) réponse(s) sur {{ attempt.total }}. {{ attempt.score === attempt.total ? 'Toutes les notions sont maîtrisées sur cette tentative.' : 'Prenez le temps de comprendre les questions à retravailler.' }}</p><a class="text-link" [routerLink]="['/student/quizzes', attempt.quizId]">Refaire ce quiz →</a></div><div class="score-circle"><strong>{{ attempt.grade20 | number:'1.0-1' }}</strong><span>sur 20</span></div></section>
      <section class="section-block"><p class="eyebrow">Comprendre pour progresser</p><h2>Vos réponses, en détail</h2><div class="results-list">@for (answer of attempt.answers; track answer.questionId; let index = $index) {
        <article class="card result-question"><div class="question-header"><h3><span class="question-number">{{ index + 1 }}</span>{{ answer.prompt }}</h3><span [class]="'pill ' + (answer.correct ? 'status-published' : 'status-failed')">{{ answer.correct ? 'Correct' : 'À retravailler' }}</span></div><div class="result-choices">@for (option of answer.options; track $index; let optionIndex = $index) { <div class="result-choice" [class.is-correct]="optionIndex === answer.correctIndex" [class.is-wrong]="optionIndex === answer.selectedIndex && !answer.correct"><span class="option-letter">{{ letters[optionIndex] }}</span><span>{{ option }}</span>@if (optionIndex === answer.correctIndex) { <strong>✓ Bonne réponse</strong> } @else if (optionIndex === answer.selectedIndex) { <strong>Votre réponse</strong> }</div> }</div>
        @if (!answer.correct) { <div class="explanation-area"><button class="button secondary small" [disabled]="explanations()[answer.questionId]?.loading" (click)="explain(answer.questionId)">{{ explanations()[answer.questionId]?.loading ? 'Affichage de l’explication…' : explanations()[answer.questionId]?.text ? 'Relire l’explication' : 'Comprendre mon erreur' }}</button><span class="field-help">Explication validée par l’enseignant</span>@if (explanations()[answer.questionId]; as explanation) { @if (explanation.text) { <p class="explanation-text" aria-live="polite" [attr.aria-busy]="explanation.loading">{{ explanation.text }}@if (explanation.loading) { <span class="typing-cursor" aria-hidden="true"></span> }</p> } @if (explanation.error) { <p class="error-text" role="alert">{{ explanation.error }}</p> } }</div> }
        </article>
      }</div></section><a class="button" routerLink="/student">Choisir un autre quiz →</a>
    } @else if (loading()) { <p class="empty-state" role="status">Chargement de votre résultat…</p> }
  `
})
export class ResultComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService); private readonly route = inject(ActivatedRoute); private readonly controllers = new Map<string, AbortController>();
  readonly result = signal<AttemptResult | null>(null); readonly loading = signal(true); readonly error = signal(''); readonly explanations = signal<Record<string, Explanation>>({}); readonly letters = ['A', 'B', 'C', 'D'];
  async ngOnInit(): Promise<void> { try { this.result.set(await this.api.attempt(this.route.snapshot.paramMap.get('id') || '')); } catch (error) { this.error.set(errorMessage(error)); } finally { this.loading.set(false); } }
  ngOnDestroy(): void { for (const controller of this.controllers.values()) controller.abort(); this.controllers.clear(); }
  async explain(questionId: string): Promise<void> {
    const attempt = this.result(); if (!attempt || this.explanations()[questionId]?.loading) return;
    const controller = new AbortController(); this.controllers.set(questionId, controller); this.explanations.update(all => ({ ...all, [questionId]: { text: '', loading: true, error: '' } }));
    try { await this.api.explanation(attempt.id, questionId, token => this.explanations.update(all => ({ ...all, [questionId]: { ...all[questionId], text: all[questionId].text + token } })), controller.signal); }
    catch (error) { if (!controller.signal.aborted) this.explanations.update(all => ({ ...all, [questionId]: { ...all[questionId], error: errorMessage(error) } })); }
    finally { this.controllers.delete(questionId); this.explanations.update(all => ({ ...all, [questionId]: { ...all[questionId], loading: false } })); }
  }
}
