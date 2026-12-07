import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AttemptResult, PublishedQuiz, difficultyLabel } from '../core/models';
import { NoticeComponent } from '../shared/notice.component';
@Component({
  selector: 'app-catalogue', standalone: true, imports: [RouterLink, DatePipe, DecimalPipe, FormsModule, NoticeComponent],
  template: `
    <section class="student-hero"><div><p class="eyebrow">Votre espace de révision</p><h1>Une notion à la fois,<br><em>vous progressez.</em></h1><p>Choisissez un quiz, testez vos connaissances et comprenez vos erreurs grâce aux explications validées par votre enseignant.</p><span class="validation-seal">✓ Tous les quiz sont validés par un enseignant</span></div><img src="learning.svg" alt="Livre ouvert et fiches de révision" width="380" height="210"></section>
    <app-notice [text]="error()" kind="error" />
    <section class="section-block"><div class="section-heading"><div><p class="eyebrow">À vous de choisir</p><h2>Quiz disponibles</h2></div><button class="button secondary small" (click)="load()" [disabled]="loading()">Actualiser</button></div><label class="sr-only" for="search">Rechercher un quiz</label><input class="search-input" id="search" type="search" [ngModel]="search()" (ngModelChange)="search.set($event)" placeholder="Rechercher par titre…">
      @if (loading()) { <p class="empty-state" role="status">Chargement des quiz publiés…</p> } @else if (!filtered().length) { <div class="empty-state"><h3>{{ search() ? 'Aucun quiz ne correspond à votre recherche' : 'Les premiers quiz arrivent bientôt' }}</h3><p>{{ search() ? 'Essayez un autre titre.' : 'Les quiz apparaîtront ici après la validation et la publication par votre enseignant.' }}</p></div> }
      <div class="quiz-grid">@for (quiz of filtered(); track quiz.id; let index = $index) { <article class="card quiz-card student-quiz-card"><div class="quiz-illustration" [class]="'quiz-illustration tone-' + index % 3" aria-hidden="true"><span>{{ index + 1 < 10 ? '0' : '' }}{{ index + 1 }}</span><svg width="60" height="60" viewBox="0 0 60 60"><path d="M10 15h17c4 0 6 3 6 6v28c-2-3-5-4-8-4H10zM50 15H33v34c2-3 5-4 8-4h9z" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linejoin="round"/><path d="M16 24h10m-10 7h10m14-7h4m-4 7h4" stroke="currentColor" stroke-width="2"/></svg></div><div class="student-card-body"><span class="pill neutral">{{ difficulties[quiz.difficulty] }}</span><h3>{{ quiz.title }}</h3><p class="muted">{{ quiz.questionCount }} questions · À votre rythme</p><a class="button full-width" [routerLink]="['/student/quizzes', quiz.id]">Commencer le quiz →</a></div></article> }</div>
    </section>
    <section class="section-block"><div class="section-heading"><div><p class="eyebrow">Votre parcours</p><h2>Dernières tentatives</h2></div></div>@if (!attempts().length) { <div class="card empty-state"><p>Vos résultats s’afficheront ici après votre premier quiz.</p></div> } @else { <div class="card history-list">@for (attempt of attempts().slice(0, 10); track attempt.id) { <a [routerLink]="['/student/attempts', attempt.id]" class="history-row"><div><h3>{{ attempt.title }}</h3><span class="muted small-text">{{ attempt.submittedAt | date:'dd/MM/yyyy à HH:mm' }}</span></div><strong>{{ attempt.grade20 | number:'1.0-1' }}<span>/20</span></strong><span aria-hidden="true">→</span></a> }</div> }</section>
  `
})
export class CatalogueComponent implements OnInit {
  private readonly api = inject(ApiService); readonly quizzes = signal<PublishedQuiz[]>([]); readonly attempts = signal<AttemptResult[]>([]); readonly loading = signal(false); readonly error = signal(''); readonly search = signal(''); readonly difficulties = difficultyLabel;
  readonly filtered = computed(() => this.quizzes().filter(q => q.title.toLocaleLowerCase('fr').includes(this.search().toLocaleLowerCase('fr'))));
  async ngOnInit(): Promise<void> { await this.load(); }
  async load(): Promise<void> { if (this.loading()) return; this.loading.set(true); this.error.set(''); try { const [quizzes, attempts] = await Promise.all([this.api.catalogue(), this.api.attempts()]); this.quizzes.set(quizzes); this.attempts.set(attempts.slice().sort((a, b) => b.submittedAt.localeCompare(a.submittedAt))); } catch (error) { this.error.set(errorMessage(error)); } finally { this.loading.set(false); } }
}
