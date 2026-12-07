import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { StudentQuiz, difficultyLabel } from '../core/models';
import { NoticeComponent } from '../shared/notice.component';
@Component({
  selector: 'app-player', standalone: true, imports: [RouterLink, NoticeComponent],
  template: `
    <a class="back-link" routerLink="/student">← Mes révisions</a><app-notice [text]="error()" kind="error" />
    @if (quiz(); as current) {
      <section class="page-heading"><div><p class="eyebrow">À vous de jouer</p><h1>{{ current.title }}</h1><p>{{ difficulties[current.difficulty] }} · {{ current.questions.length }} questions · Une seule réponse par question</p></div><span class="validation-seal">✓ Quiz validé</span></section>
      <div class="quiz-progress"><div><strong>{{ answers().size }}/{{ current.questions.length }}</strong><span>questions renseignées</span></div><progress [value]="answers().size" [max]="current.questions.length" aria-label="Questions renseignées"></progress></div>
      <form (submit)="submit($event)"><div class="player-questions">@for (question of current.questions; track question.id; let index = $index) { <fieldset class="card player-question" [disabled]="busy()"><legend><span class="question-number">{{ index + 1 }}</span><span>{{ question.prompt }}</span></legend><div class="answer-options">@for (option of question.options; track $index; let optionIndex = $index) { <label class="answer-option" [class.selected]="answers().get(question.id) === optionIndex"><input type="radio" [name]="question.id" [value]="optionIndex" [checked]="answers().get(question.id) === optionIndex" (change)="choose(question.id, optionIndex)" required><span class="option-letter">{{ letters[optionIndex] }}</span><span>{{ option }}</span></label> }</div></fieldset> }</div><section class="publish-panel"><div><h2>Vous avez terminé ?</h2><p>{{ complete() ? 'Votre résultat et le détail des réponses seront disponibles immédiatement.' : 'Répondez à toutes les questions avant de remettre votre tentative.' }}</p></div><button class="button" type="submit" [disabled]="busy() || !complete()">{{ busy() ? 'Correction en cours…' : 'Valider ma tentative' }}</button></section></form>
    } @else if (loading()) { <p class="empty-state" role="status">Préparation de votre quiz…</p> }
  `
})
export class PlayerComponent implements OnInit {
  private readonly api = inject(ApiService); private readonly route = inject(ActivatedRoute); private readonly router = inject(Router);
  readonly quiz = signal<StudentQuiz | null>(null); readonly answers = signal(new Map<string, number>()); readonly loading = signal(true); readonly busy = signal(false); readonly error = signal('');
  readonly complete = computed(() => !!this.quiz()?.questions.length && this.answers().size === this.quiz()?.questions.length);
  readonly difficulties = difficultyLabel; readonly letters = ['A', 'B', 'C', 'D'];
  async ngOnInit(): Promise<void> { try { this.quiz.set(await this.api.studentQuiz(this.route.snapshot.paramMap.get('id') || '')); } catch (error) { this.error.set(errorMessage(error)); } finally { this.loading.set(false); } }
  choose(questionId: string, selectedIndex: number): void { this.answers.update(answers => new Map(answers).set(questionId, selectedIndex)); }
  async submit(event: Event): Promise<void> {
    event.preventDefault(); const quiz = this.quiz(); if (!quiz || !this.complete() || this.busy()) return;
    this.busy.set(true); this.error.set('');
    try { const result = await this.api.submit(quiz.id, Array.from(this.answers(), ([questionId, selectedIndex]) => ({ questionId, selectedIndex }))); await this.router.navigate(['/student/attempts', result.id]); }
    catch (error) { this.error.set(errorMessage(error)); } finally { this.busy.set(false); }
  }
}
