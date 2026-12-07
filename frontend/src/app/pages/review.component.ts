import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { Question, Quiz, difficultyLabel, statusLabel } from '../core/models';
import { NoticeComponent } from '../shared/notice.component';
@Component({
  selector: 'app-review', standalone: true, imports: [FormsModule, RouterLink, NoticeComponent],
  template: `
    <a class="back-link" routerLink="/teacher">← Espace enseignant</a>
    <app-notice [text]="error()" kind="error" /><app-notice [text]="message()" kind="success" />
    @if (quiz(); as current) {
      <section class="page-heading"><div><p class="eyebrow">{{ current.status === 'PUBLISHED' ? 'Quiz publié' : 'Relecture pédagogique' }}</p><h1>{{ current.title }}</h1><p>{{ difficulties[current.difficulty] }} · {{ current.questions.length || current.questionCount }} questions</p></div><span [class]="'pill large status-' + current.status.toLowerCase()">{{ statuses[current.status] }}</span></section>
      @if (current.generationSource?.toLowerCase()?.includes('fixture')) { <app-notice kind="info" text="Ce brouillon provient du jeu de démonstration déterministe. Il n’a pas été généré par un modèle d’IA." /> }
      @if (current.status === 'QUEUED' || current.status === 'GENERATING') { <section class="empty-state"><span class="loading-ring" aria-hidden="true"></span><h2>Votre brouillon est en préparation</h2><p>Vous pouvez revenir à votre espace. La demande est enregistrée et cette page s’actualise automatiquement.</p></section> }
      @else if (current.status === 'FAILED') { <section class="card empty-state"><h2>La génération n’a pas abouti</h2><p>{{ current.errorMessage || 'Le modèle est temporairement indisponible.' }}</p><button class="button" [disabled]="busy()" (click)="retry()">Relancer la génération</button></section> }
      @else {
        <div class="review-summary card"><div><h2>{{ current.status === 'PUBLISHED' ? 'Un contenu validé, prêt à apprendre' : 'Votre validation fait la différence' }}</h2><p>{{ current.status === 'PUBLISHED' ? 'Ce quiz est accessible aux étudiants. Sa version publiée reste inchangée pour préserver les résultats.' : 'Vérifiez le sens, les quatre choix, la bonne réponse et l’explication. Toute modification doit être enregistrée puis validée à nouveau.' }}</p></div><div class="review-count"><strong>{{ approved() }}/{{ current.questions.length }}</strong><span>questions validées</span></div></div>
        @for (question of current.questions; track question.id; let index = $index) {
          <section class="card question-editor" [attr.aria-labelledby]="'q-label-' + question.id"><div class="question-header"><h2 [id]="'q-label-' + question.id">Question {{ index + 1 }}</h2><span [class]="'pill ' + (question.approved && !dirty().has(question.id) ? 'status-published' : 'status-draft')">{{ dirty().has(question.id) ? 'Modifications à enregistrer' : question.approved ? 'Validée' : 'À vérifier' }}</span></div>
            <label [for]="'prompt-' + question.id">Énoncé</label><textarea [id]="'prompt-' + question.id" [(ngModel)]="question.prompt" (ngModelChange)="markDirty(question.id)" rows="2" [disabled]="current.status !== 'DRAFT' || busy()" maxlength="2000"></textarea>
            <div class="option-editor-grid">@for (option of question.options; track $index; let optionIndex = $index) { <div><label [for]="'option-' + question.id + '-' + optionIndex">Choix {{ letters[optionIndex] }}</label><input [id]="'option-' + question.id + '-' + optionIndex" [(ngModel)]="question.options[optionIndex]" (ngModelChange)="markDirty(question.id)" [disabled]="current.status !== 'DRAFT' || busy()" maxlength="1000"></div> }</div>
            <label [for]="'correct-' + question.id">Bonne réponse</label><select [id]="'correct-' + question.id" [(ngModel)]="question.correctIndex" (ngModelChange)="markDirty(question.id)" [disabled]="current.status !== 'DRAFT' || busy()">@for (option of question.options; track $index; let optionIndex = $index) { <option [ngValue]="optionIndex">Choix {{ letters[optionIndex] }}</option> }</select>
            <label [for]="'explanation-' + question.id">Explication proposée à l’étudiant</label><textarea [id]="'explanation-' + question.id" [(ngModel)]="question.explanation" (ngModelChange)="markDirty(question.id)" rows="3" [disabled]="current.status !== 'DRAFT' || busy()" maxlength="6000"></textarea><p class="field-help">Cette explication sera affichée mot par mot à la demande d’un étudiant après une réponse incorrecte.</p>
            @if (current.status === 'DRAFT') { <div class="question-actions"><button class="button secondary small" [disabled]="busy() || !dirty().has(question.id)" (click)="save(question)">Enregistrer les corrections</button><button class="button small" [disabled]="busy() || dirty().has(question.id) || question.approved" (click)="approve(question.id)">{{ question.approved && !dirty().has(question.id) ? 'Question validée' : 'J’ai vérifié cette question' }}</button><button class="button danger small" [disabled]="busy() || current.questions.length <= 5" (click)="remove(question.id)" title="Un quiz publié doit conserver au moins 5 questions.">Supprimer</button></div> }
          </section>
        }
        @if (current.status === 'DRAFT') { <section class="publish-panel"><div><h2>Prêt à le partager ?</h2><p>{{ canPublish() ? 'Chaque question et son explication sont validées.' : 'Enregistrez les modifications et validez toutes les questions. Le quiz doit en contenir entre 5 et 20.' }}</p></div><button class="button" [disabled]="!canPublish() || busy()" (click)="publish()">Publier pour les étudiants</button></section> }
        @else { <a class="button" [routerLink]="['/teacher/quizzes', current.id, 'dashboard']">Consulter les résultats →</a> }
      }
    } @else if (loading()) { <p class="empty-state" role="status">Chargement du quiz…</p> }
  `
})
export class ReviewComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService); private readonly route = inject(ActivatedRoute);
  readonly quiz = signal<Quiz | null>(null); readonly dirty = signal(new Set<string>()); readonly error = signal(''); readonly message = signal(''); readonly loading = signal(true); readonly busy = signal(false);
  readonly approved = computed(() => this.quiz()?.questions.filter(q => q.approved && !this.dirty().has(q.id)).length ?? 0);
  readonly canPublish = computed(() => { const q = this.quiz(); return !!q && q.status === 'DRAFT' && q.questions.length >= 5 && q.questions.length <= 20 && this.approved() === q.questions.length && !this.dirty().size; });
  readonly difficulties = difficultyLabel; readonly statuses = statusLabel; readonly letters = ['A', 'B', 'C', 'D'];
  private id = ''; private timer?: ReturnType<typeof setInterval>; private fetching = false; private destroyed = false;
  async ngOnInit(): Promise<void> { this.id = this.route.snapshot.paramMap.get('id') || ''; await this.load(); if (!this.destroyed) this.timer = setInterval(() => { if (['QUEUED', 'GENERATING'].includes(this.quiz()?.status || '') && !this.fetching) void this.load(); }, 4000); }
  ngOnDestroy(): void { this.destroyed = true; if (this.timer) clearInterval(this.timer); }
  private async load(): Promise<void> { this.fetching = true; try { const q = await this.api.teacherQuiz(this.id); if (!this.destroyed) { const previous = this.quiz()?.status; this.quiz.set(q); if (q.status === 'DRAFT' && ['QUEUED', 'GENERATING'].includes(previous || '')) this.message.set('Le brouillon est prêt. Vous pouvez commencer votre relecture.'); } } catch (error) { this.error.set(errorMessage(error)); } finally { this.loading.set(false); this.fetching = false; } }
  markDirty(id: string): void { this.dirty.update(ids => new Set([...ids, id])); this.message.set(''); }
  private async action(operation: () => Promise<Quiz>, success: string, resolvedId?: string): Promise<void> {
    if (this.busy()) return; this.busy.set(true); this.error.set(''); this.message.set('');
    try {
      const changed = await operation();
      // Preserve unsaved edits in other cards after a response returning the whole quiz.
      const old = new Map(this.quiz()?.questions.map(q => [q.id, q]) ?? []);
      changed.questions = changed.questions.map(q => q.id !== resolvedId && this.dirty().has(q.id) ? old.get(q.id) ?? q : q);
      this.quiz.set(changed);
      if (resolvedId) this.dirty.update(ids => { const next = new Set(ids); next.delete(resolvedId); return next; });
      this.message.set(success);
    } catch (error) { this.error.set(errorMessage(error)); } finally { this.busy.set(false); }
  }
  async save(question: Question): Promise<void> {
    if (!question.prompt.trim() || !question.explanation.trim() || question.options.some(o => !o.trim()) || new Set(question.options.map(o => o.trim().toLowerCase())).size !== 4) { this.error.set('L’énoncé, l’explication et quatre choix distincts doivent être renseignés.'); return; }
    await this.action(() => this.api.edit(this.id, question), 'Corrections enregistrées. Vérifiez puis validez à nouveau cette question.', question.id);
  }
  async approve(id: string): Promise<void> { await this.action(() => this.api.approve(this.id, id), 'Question, réponses et explication validées.', id); }
  async remove(id: string): Promise<void> { if (confirm('Supprimer définitivement cette question du brouillon ?')) await this.action(() => this.api.deleteQuestion(this.id, id), 'Question supprimée du brouillon.', id); }
  async retry(): Promise<void> { await this.action(() => this.api.retry(this.id), 'Une nouvelle demande de génération a été enregistrée.'); }
  async publish(): Promise<void> { if (this.canPublish()) await this.action(() => this.api.publish(this.id), 'Quiz publié. Les étudiants peuvent maintenant s’entraîner.'); }
}
