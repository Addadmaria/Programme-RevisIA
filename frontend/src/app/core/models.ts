export type Role = 'TEACHER' | 'STUDENT';
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD';
export type QuizStatus = 'QUEUED' | 'GENERATING' | 'DRAFT' | 'FAILED' | 'PUBLISHED';
export interface User { id: string; email: string; fullName: string; role: Role; }
export interface LoginResponse { token: string; expiresIn: number; user: User; }
export interface Course { id: string; title: string; teacherId: string; createdAt: string; fileName: string; }
export interface Question { id: string; prompt: string; options: string[]; correctIndex: number; explanation: string; approved: boolean; }
export interface Quiz {
  id: string; courseId: string; teacherId: string; title: string; difficulty: Difficulty;
  status: QuizStatus; questionCount: number; generationSource: string | null;
  errorMessage: string | null; createdAt: string; publishedAt: string | null; questions: Question[];
}
export interface PublishedQuiz { id: string; title: string; difficulty: Difficulty; questionCount: number; publishedAt: string | null; }
export interface StudentQuestion { id: string; prompt: string; options: string[]; }
export interface StudentQuiz { id: string; title: string; difficulty: Difficulty; questions: StudentQuestion[]; }
export interface GradedAnswer { questionId: string; prompt: string; options: string[]; selectedIndex: number; correctIndex: number; correct: boolean; }
export interface AttemptResult { id: string; quizId: string; title: string; score: number; total: number; grade20: number; submittedAt: string; answers: GradedAnswer[]; }
export interface QuestionStat { questionId: string; prompt: string; wrong: number; total: number; rate: number; }
export interface Dashboard { quizId: string; title: string; attempts: number; average: number; mostMissed: QuestionStat[]; }
export const difficultyLabel: Record<Difficulty, string> = { EASY: 'Facile', MEDIUM: 'Intermédiaire', HARD: 'Avancé' };
export const statusLabel: Record<QuizStatus, string> = { QUEUED: 'En attente', GENERATING: 'Génération en cours', DRAFT: 'À relire', FAILED: 'À relancer', PUBLISHED: 'Publié' };
