import { Component, inject, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { Course } from '../core/models';
import { NoticeComponent } from './notice.component';
@Component({
  selector: 'app-course-upload', standalone: true, imports: [FormsModule, NoticeComponent],
  template: `
    <section class="card form-card"><div class="section-number">01</div><h2>Déposer un cours</h2><p class="muted">Un document PDF contenant du texte lisible.</p>
      <app-notice [text]="error()" kind="error" />
      <form (ngSubmit)="upload()" #form="ngForm">
        <label for="course-title">Titre du cours</label><input id="course-title" name="title" [(ngModel)]="title" required maxlength="180" placeholder="Ex. Introduction aux services web">
        <label for="course-file">Document PDF</label><div class="file-picker"><input id="course-file" type="file" accept="application/pdf,.pdf" (change)="chooseFile($event)" [disabled]="busy()"><p>10 Mo maximum · 200 pages maximum<br>Les PDF scannés nécessitent une reconnaissance de texte préalable.</p></div>
        <button class="button full-width" type="submit" [disabled]="form.invalid || !file || busy()">{{ busy() ? 'Import du document…' : 'Importer le cours' }}</button>
      </form>
    </section>
  `
})
export class CourseUploadComponent {
  private readonly api = inject(ApiService);
  readonly added = output<Course>(); readonly busy = signal(false); readonly error = signal('');
  title = ''; file: File | null = null; private fileInput: HTMLInputElement | null = null;
  chooseFile(event: Event): void {
    this.fileInput = event.target as HTMLInputElement; this.file = this.fileInput.files?.[0] ?? null; this.error.set('');
    if (this.file && (!this.file.name.toLowerCase().endsWith('.pdf') || this.file.size > 10 * 1024 * 1024)) {
      this.error.set('Choisissez un PDF de 10 Mo maximum.'); this.file = null; this.fileInput.value = '';
    }
  }
  async upload(): Promise<void> {
    if (!this.file || !this.title.trim() || this.busy()) return;
    this.busy.set(true); this.error.set('');
    try { const course = await this.api.upload(this.title.trim(), this.file); this.added.emit(course); this.title = ''; this.file = null; if (this.fileInput) this.fileInput.value = ''; }
    catch (error) { this.error.set(errorMessage(error)); } finally { this.busy.set(false); }
  }
}
