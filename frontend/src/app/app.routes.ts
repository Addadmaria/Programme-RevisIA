import { Routes } from '@angular/router';
import { roleGuard } from './core/auth.service';
import { LoginComponent } from './pages/login.component';
import { TeacherComponent } from './pages/teacher.component';
import { ReviewComponent } from './pages/review.component';
import { DashboardComponent } from './pages/dashboard.component';
import { CatalogueComponent } from './pages/catalogue.component';
import { PlayerComponent } from './pages/player.component';
import { ResultComponent } from './pages/result.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent, title: 'Connexion | RévisIA' },
  { path: 'teacher', component: TeacherComponent, canActivate: [roleGuard('TEACHER')], title: 'Espace enseignant | RévisIA' },
  { path: 'teacher/quizzes/:id', component: ReviewComponent, canActivate: [roleGuard('TEACHER')], title: 'Relecture du quiz | RévisIA' },
  { path: 'teacher/quizzes/:id/dashboard', component: DashboardComponent, canActivate: [roleGuard('TEACHER')], title: 'Résultats du quiz | RévisIA' },
  { path: 'student', component: CatalogueComponent, canActivate: [roleGuard('STUDENT')], title: 'Mes révisions | RévisIA' },
  { path: 'student/quizzes/:id', component: PlayerComponent, canActivate: [roleGuard('STUDENT')], title: 'À vous de jouer | RévisIA' },
  { path: 'student/attempts/:id', component: ResultComponent, canActivate: [roleGuard('STUDENT')], title: 'Mon résultat | RévisIA' },
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: '**', redirectTo: 'login' }
];
