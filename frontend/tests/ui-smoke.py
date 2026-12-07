"""Parcours de l'interface avec API simulée, réservé aux tests.
Prérequis : pip install playwright && python -m playwright install chromium
Démarrer le build : python -m http.server 4310 --directory dist/revisia/browser
Puis : python tests/ui-smoke.py
Ce test ne remplace pas un test d'intégration avec les microservices réels.
"""
import json
import os
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

now = '2026-12-03T10:00:00Z'
questions = [dict(id=f'q-{i}', prompt=f'Quelle est la propriété {i} d’un service REST ?', options=['Sans état', 'Toujours local', 'Sans requête', 'Sans ressource'], correctIndex=0, explanation='Un service REST sans état traite chaque requête de façon autonome.', approved=False) for i in range(1, 6)]
quiz = dict(id='quiz-1', courseId='course-1', teacherId='teacher-1', title='Les fondamentaux de REST', difficulty='MEDIUM', status='DRAFT', questionCount=5, generationSource='fixture', errorMessage=None, createdAt=now, publishedAt=None, questions=questions)
course = dict(id='course-1', title='Services web', teacherId='teacher-1', createdAt=now, fileName='cours.pdf')
summary = dict(id='quiz-1', title=quiz['title'], difficulty='MEDIUM', questionCount=5, publishedAt=now)
result = dict(id='attempt-1', quizId='quiz-1', title=quiz['title'], score=4, total=5, grade20=16, submittedAt=now, answers=[])
artifacts = Path(os.environ.get('UI_ARTIFACTS', '.visualtmp')); artifacts.mkdir(exist_ok=True)

def reply(route, data, status=200): route.fulfill(status=status, content_type='application/json', body=json.dumps(data))
def api(route):
    request = route.request; path = request.url.split('4310')[-1]; method = request.method
    if path == '/api/auth/login':
        email = request.post_data_json['email']; role = 'TEACHER' if email.startswith('teacher') else 'STUDENT'
        return reply(route, dict(token='test-token', expiresIn=7200, user=dict(id='teacher-1' if role == 'TEACHER' else 'student-1', email=email, fullName='Compte de test', role=role)))
    assert request.headers.get('authorization') == 'Bearer test-token', path
    if path == '/api/teacher/courses': return reply(route, [course] if method == 'GET' else course, 200 if method == 'GET' else 201)
    if path == '/api/teacher/quizzes': return reply(route, [quiz] if method == 'GET' else quiz, 200 if method == 'GET' else 202)
    if path == '/api/teacher/quizzes/quiz-1': return reply(route, quiz)
    if path.endswith('/publish'):
        assert all(q['approved'] for q in questions)
        quiz['status'] = 'PUBLISHED'; quiz['publishedAt'] = now; return reply(route, quiz)
    if '/questions/' in path:
        question_id = path.split('/questions/')[1].split('/')[0]; question = next(q for q in questions if q['id'] == question_id)
        if path.endswith('/approve'): question['approved'] = True
        elif method == 'PUT': question.update(request.post_data_json); question['approved'] = False
        return reply(route, quiz)
    if path == '/api/quizzes/quiz-1': return reply(route, dict(id='quiz-1', title=quiz['title'], difficulty='MEDIUM', questions=[dict(id=q['id'], prompt=q['prompt'], options=q['options']) for q in questions]))
    if path == '/api/attempts' and method == 'POST':
        answers = request.post_data_json['answers']; assert len(answers) == 5
        result['answers'] = [dict(questionId=q['id'], prompt=q['prompt'], options=q['options'], selectedIndex=next(a['selectedIndex'] for a in answers if a['questionId'] == q['id']), correctIndex=0, correct=next(a['selectedIndex'] for a in answers if a['questionId'] == q['id']) == 0) for q in questions]
        return reply(route, result, 201)
    if path == '/api/attempts': return reply(route, [result] if result['answers'] else [])
    if path.endswith('/explanation'):
        text = ''.join('event: token\ndata: ' + json.dumps({'token': token + ' '}) + '\n\n' for token in questions[0]['explanation'].split(' ')) + 'event: done\ndata: {}\n\n'
        return route.fulfill(status=200, content_type='text/event-stream', body=text)
    if path == '/api/attempts/attempt-1': return reply(route, result)
    raise AssertionError(f'Route non couverte : {method} {path}')

def graphql(route):
    query = route.request.post_data_json['query']
    if 'publishedQuizzes' in query: return reply(route, {'data': {'publishedQuizzes': [summary] if quiz['status'] == 'PUBLISHED' else []}})
    return reply(route, {'data': {'dashboard': dict(quizId='quiz-1', title=quiz['title'], attempts=1, average=16, mostMissed=[dict(questionId=q['id'], prompt=q['prompt'], wrong=1 if i == 0 else 0, total=1, rate=100 if i == 0 else 0) for i,q in enumerate(questions)])}})

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, args=['--no-sandbox'])
    context = browser.new_context(viewport={'width': 1440, 'height': 1100})
    context.route('**/api/**', api); context.route('**/graphql', graphql)
    page = context.new_page(); errors = []; page.on('pageerror', lambda error: errors.append(str(error)))
    page.goto('http://localhost:4310/'); expect(page.get_by_role('heading', name='Se connecter')).to_be_visible()
    page.screenshot(path=str(artifacts / 'login-desktop.png'), full_page=True)
    page.set_viewport_size({'width': 390, 'height': 844}); page.screenshot(path=str(artifacts / 'login-mobile.png'), full_page=True)
    assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'), 'Débordement horizontal mobile'
    page.set_viewport_size({'width': 1440, 'height': 1100})
    page.get_by_label('Adresse e-mail').fill('teacher@revisia.local'); page.get_by_label('Mot de passe', exact=True).fill('RevisIA2026!'); page.get_by_role('button', name='Accéder à mon espace').click()
    expect(page.get_by_role('heading', name='Du cours au déclic.')).to_be_visible()
    page.screenshot(path=str(artifacts / 'teacher-desktop.png'), full_page=True)
    page.get_by_role('link', name='Relire le brouillon').click()
    expect(page.get_by_role('heading', name='Les fondamentaux de REST')).to_be_visible()
    page.get_by_label('Énoncé').first.fill('Quelle propriété décrit REST ?')
    expect(page.get_by_role('button', name='J’ai vérifié cette question').first).to_be_disabled()
    page.get_by_role('button', name='Enregistrer les corrections').first.click()
    expect(page.get_by_role('button', name='J’ai vérifié cette question').first).to_be_enabled()
    for i in range(1, 6):
        page.get_by_role('button', name='J’ai vérifié cette question').first.click()
        expect(page.get_by_text(f'{i}/5', exact=True)).to_be_visible()
    page.get_by_role('button', name='Publier pour les étudiants').click()
    expect(page.get_by_role('link', name='Consulter les résultats')).to_be_visible()
    page.get_by_role('link', name='Consulter les résultats').click()
    expect(page.get_by_role('heading', name='Questions les plus ratées')).to_be_visible()
    page.screenshot(path=str(artifacts / 'dashboard-desktop.png'), full_page=True)
    page.get_by_role('button', name='Déconnexion').click()
    page.get_by_label('Adresse e-mail').fill('student01@revisia.local'); page.get_by_label('Mot de passe', exact=True).fill('RevisIA2026!'); page.get_by_role('button', name='Accéder à mon espace').click()
    expect(page.get_by_role('heading', name='Quiz disponibles')).to_be_visible()
    page.screenshot(path=str(artifacts / 'student-desktop.png'), full_page=True)
    page.get_by_role('link', name='Commencer le quiz').click()
    expect(page.get_by_role('button', name='Valider ma tentative')).to_be_disabled()
    for i in range(1, 6): page.locator(f'input[name="q-{i}"][value="{1 if i == 1 else 0}"]').check()
    page.get_by_role('button', name='Valider ma tentative').click()
    expect(page.get_by_role('heading', name='Vos réponses, en détail')).to_be_visible()
    page.get_by_role('button', name='Comprendre mon erreur').click()
    expect(page.locator('.explanation-text')).to_contain_text('de façon autonome.')
    page.screenshot(path=str(artifacts / 'result-desktop.png'), full_page=True)
    assert not errors, errors
    browser.close()
    print('PASS: connexion, relecture, édition, approbations, publication, tableau de bord GraphQL, catalogue, tentative, explication SSE et largeur mobile. API simulée de test uniquement.')
