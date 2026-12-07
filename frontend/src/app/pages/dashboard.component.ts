import { Component, OnInit, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { Dashboard } from '../core/models';
import { NoticeComponent } from '../shared/notice.component';
@Component({
  selector: 'app-dashboard', standalone: true, imports: [RouterLink, DecimalPipe, NoticeComponent],
  template: `
    <a class="back-link" routerLink="/teacher">← Espace enseignant</a><app-notice [text]="error()" kind="error" />
    @if (data(); as dashboard) {
      <section class="page-heading"><div><p class="eyebrow">Suivi pédagogique</p><h1>{{ dashboard.title }}</h1><p>Identifiez les notions à reprendre avec vos étudiants.</p></div><button class="button secondary" (click)="load()" [disabled]="loading()">Actualiser</button></section>
      <div class="stat-grid"><article class="card stat-card"><span>Tentatives remises</span><strong>{{ dashboard.attempts }}</strong><p>Toutes les tentatives sont comptabilisées.</p></article><article class="card stat-card"><span>Moyenne du quiz</span><strong>{{ dashboard.average | number:'1.1-1' }}<small>/20</small></strong><p>{{ dashboard.attempts ? 'Calculée sur les tentatives remises.' : 'Aucune tentative pour le moment.' }}</p></article><article class="card stat-card highlight"><span>Questions analysées</span><strong>{{ dashboard.mostMissed.length }}</strong><p>Les erreurs révèlent les points à retravailler.</p></article></div>
      <section class="card table-card"><div class="section-heading"><div><p class="eyebrow">Comprendre les difficultés</p><h2>Questions les plus ratées</h2></div></div>@if (!dashboard.attempts) { <div class="empty-state"><h3>Les premiers résultats arrivent bientôt</h3><p>Les indicateurs se rempliront dès qu’un étudiant remettra une tentative.</p></div> } @else { <div class="table-scroll"><table><thead><tr><th scope="col">Question</th><th scope="col">Réponses incorrectes</th><th scope="col">Taux d’erreur</th></tr></thead><tbody>@for (stat of dashboard.mostMissed; track stat.questionId) { <tr><th scope="row">{{ stat.prompt }}</th><td>{{ stat.wrong }} / {{ stat.total }}</td><td><div class="rate-cell"><div class="rate-track" aria-hidden="true"><span [style.width.%]="stat.rate"></span></div><span>{{ stat.rate | number:'1.0-1' }} %</span></div></td></tr> }</tbody></table></div> }</section>
      <p class="field-help">Une tentative vaut un point par bonne réponse ; la note est ramenée sur 20. Un étudiant peut effectuer plusieurs tentatives.</p>
    } @else if (loading()) { <p class="empty-state" role="status">Chargement des indicateurs…</p> }
  `
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService); private readonly route = inject(ActivatedRoute);
  readonly data = signal<Dashboard | null>(null); readonly loading = signal(false); readonly error = signal('');
  async ngOnInit(): Promise<void> { await this.load(); }
  async load(): Promise<void> { if (this.loading()) return; this.loading.set(true); this.error.set(''); try { this.data.set(await this.api.dashboard(this.route.snapshot.paramMap.get('id') || '')); } catch (error) { this.error.set(errorMessage(error)); } finally { this.loading.set(false); } }
}
