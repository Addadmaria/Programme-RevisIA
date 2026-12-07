import { Component, OnDestroy, OnInit, inject, signal, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { Course, Difficulty, Quiz, difficultyLabel, statusLabel } from '../core/models';
import { NoticeComponent } from '../shared/notice.component';
import { CourseUploadComponent } from '../shared/course-upload.component';
@Component({
  selector: 'app-teacher', standalone: true, imports: [FormsModule, RouterLink, DatePipe, NoticeComponent, CourseUploadComponent],
  template: `
    <section class="page-heading"><div><p class="eyebrow">Espace enseignant</p><h1>Du cours au déclic.</h1><p>Vous gardez la maîtrise des contenus à chaque étape.</p></div><div class="heading-stamp"><strong>{{ quizzes().length }}</strong><span>quiz dans votre espace</span></div></section>
    <app-notice [text]="error()" kind="error" /><app-notice [text]="message()" kind="success" />
    <div class="workflow-strip"><span><b>1</b>Déposer un PDF</span><span><b>2</b>Générer un brouillon</span><span><b>3</b>Relire et valider</span><span><b>4</b>Publier et suivre</span></div>
    <div class="two-columns"><app-course-upload (added)="courseAdded($event)" /><section class="card form-card"><div class="section-number">02</div><h2>Préparer un quiz</h2><p class="muted">La génération continue en arrière-plan. Vous pourrez relire le brouillon dès qu’il sera prêt.</p>
      <form (ngSubmit)="generate()" #form="ngForm"><label for="source-course">Cours de référence</label><select id="source-course" name="course" [(ngModel)]="courseId" required><option value="" disabled>{{ courses().length ? 'Choisir un cours' : 'Importez d’abord un cours' }}</option>@for (course of courses(); track course.id) { <option [value]="course.id">{{ course.title }}</option> }</select><label for="quiz-title">Titre du quiz</label><input id="quiz-title" name="title" [(ngModel)]="title" maxlength="180" required placeholder="Ex. Les fondamentaux de REST"><div class="form-row"><div><label for="difficulty">Difficulté</label><select id="difficulty" name="difficulty" [(ngModel)]="difficulty"><option value="EASY">Facile</option><option value="MEDIUM">Intermédiaire</option><option value="HARD">Avancé</option></select></div><div><label for="count">Nombre de questions</label><input id="count" type="number" name="count" [(ngModel)]="count" required min="5" max="20" step="1"></div></div><button class="button full-width" [disabled]="form.invalid || busy() || !courses().length">{{ busy() ? 'Enregistrement de la demande…' : 'Générer le brouillon' }}</button></form>
    </section></div>
    <section class="section-block"><div class="section-heading"><div><p class="eyebrow">Vos ressources</p><h2>Quiz et brouillons</h2></div><button class="button secondary small" (click)="refresh()" [disabled]="refreshing()">Actualiser</button></div>
      @if (pending()) { <p class="inline-status" role="status"><span class="pulse-dot"></span>{{ pending() }} génération(s) en cours. Cette liste s’actualise automatiquement.</p> }
      @if (loading()) { <p class="empty-state" role="status">Chargement de votre espace…</p> }
      @else if (!quizzes().length) { <div class="empty-state"><h3>Votre premier quiz commence ici</h3><p>Importez un cours puis choisissez le niveau et le nombre de questions.</p></div> }
      <div class="quiz-grid">@for (quiz of quizzes(); track quiz.id) { <article class="card quiz-card"><div class="card-top"><span class="pill" [class]="'pill status-' + quiz.status.toLowerCase()">{{ statuses[quiz.status] }}</span><span class="muted small-text">{{ quiz.createdAt | date:'dd/MM/yyyy' }}</span></div><h3>{{ quiz.title }}</h3><p class="quiz-meta">{{ difficulties[quiz.difficulty] }} <span>·</span> {{ quiz.questions.length || quiz.questionCount }} questions</p>@if (quiz.status === 'FAILED') { <p class="error-text">{{ quiz.errorMessage || 'La génération n’a pas abouti. Ouvrez le quiz pour la relancer.' }}</p> }<div class="card-actions"><a class="button secondary small" [routerLink]="['/teacher/quizzes', quiz.id]">{{ quiz.status === 'DRAFT' ? 'Relire le brouillon' : 'Ouvrir le quiz' }}</a>@if (quiz.status === 'PUBLISHED') { <a class="text-link" [routerLink]="['/teacher/quizzes', quiz.id, 'dashboard']">Résultats →</a> }</div></article> }</div>
    </section>
  `
})
export class TeacherComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService); readonly courses = signal<Course[]>([]); readonly quizzes = signal<Quiz[]>([]);
  readonly loading = signal(true); readonly refreshing = signal(false); readonly busy = signal(false); readonly error = signal(''); readonly message = signal('');
  readonly pending = computed(() => this.quizzes().filter(q => q.status === 'QUEUED' || q.status === 'GENERATING').length);
  readonly difficulties = difficultyLabel; readonly statuses = statusLabel;
  courseId = ''; title = ''; difficulty: Difficulty = 'MEDIUM'; count = 10; private timer?: ReturnType<typeof setInterval>; private destroyed = false;
  async ngOnInit(): Promise<void> {
    await this.refresh();
    if (!this.destroyed) this.timer = setInterval(() => { if (this.pending() && !this.refreshing()) void this.refresh(true); }, 4000);
  }
  ngOnDestroy(): void { this.destroyed = true; if (this.timer) clearInterval(this.timer); }
  async refresh(quiet = false): Promise<void> {
    if (this.refreshing()) return; this.refreshing.set(true); if (!quiet) this.error.set('');
    try {
      const [courses, quizzes] = await Promise.all([this.api.courses(), this.api.teacherQuizzes()]);
      if (this.destroyed) return;
      const previous = new Map(this.quizzes().map(q => [q.id, q.status]));
      const ready = quizzes.filter(q => q.status === 'DRAFT' && ['QUEUED', 'GENERATING'].includes(previous.get(q.id) || ''));
      if (ready.length) this.message.set(`${ready.length} brouillon(s) prêt(s) à relire. Vérifiez chaque question et son explication avant publication.`);
      this.courses.set(courses); this.quizzes.set(quizzes);
    } catch (error) { if (!this.destroyed) this.error.set(errorMessage(error)); }
    finally { this.refreshing.set(false); this.loading.set(false); }
  }
  courseAdded(course: Course): void { this.courses.update(courses => [course, ...courses]); this.courseId = course.id; if (!this.title) this.title = course.title; this.message.set('Cours importé. Vous pouvez maintenant demander un brouillon.'); }
  async generate(): Promise<void> {
    if (this.busy() || !this.courseId || !this.title.trim() || !Number.isInteger(this.count) || this.count < 5 || this.count > 20) return;
    this.busy.set(true); this.error.set(''); this.message.set('');
    try { const quiz = await this.api.generate(this.courseId, this.title.trim(), this.difficulty, this.count); this.quizzes.update(quizzes => [quiz, ...quizzes]); this.message.set('Demande enregistrée. La génération se poursuit en arrière-plan ; le brouillon apparaîtra ici.'); }
    catch (error) { this.error.set(errorMessage(error)); } finally { this.busy.set(false); }
  }
}
