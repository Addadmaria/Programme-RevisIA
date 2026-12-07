#!/usr/bin/env python3
"""RévisIA: end-to-end acceptance scenario using only the Python 3 standard library.

The services must already be running. This script creates one course, one published
quiz and one student attempt. It never logs credentials or bearer tokens.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import math
import os
from pathlib import Path
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid


class SmokeFailure(Exception):
    """An acceptance condition or an HTTP operation failed."""


def utc_now() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


class Scenario:
    def __init__(self, base_url: str, timeout: float, password: str):
        self.base_url = base_url.rstrip("/")
        self.deadline = time.monotonic() + timeout
        self.password = password
        self.tokens: list[str] = []
        self.current_check = "Initialisation"
        self.report = {
            "schema_version": 1,
            "status": "running",
            "started_at": utc_now(),
            "base_url": self.base_url,
            "timeout_seconds": timeout,
            "checks": [],
            "created": {},
            "observations": {},
        }

    def redact(self, text: object) -> str:
        safe = str(text)
        for secret in [self.password, *self.tokens]:
            if secret:
                safe = safe.replace(secret, "[masqué]")
        return safe

    def remaining(self) -> float:
        remaining = self.deadline - time.monotonic()
        if remaining <= 0:
            raise SmokeFailure(f"Délai global dépassé pendant : {self.current_check}.")
        return remaining

    def begin(self, label: str) -> None:
        self.current_check = label
        self.remaining()

    def passed(self, details: str = "") -> None:
        check = {"name": self.current_check, "status": "passed"}
        if details:
            check["details"] = self.redact(details)
        self.report["checks"].append(check)
        print(f"[OK] {self.current_check}" + (f" — {self.redact(details)}" if details else ""), flush=True)

    @staticmethod
    def require(condition: bool, message: str) -> None:
        if not condition:
            raise SmokeFailure(message)

    def request(self, method: str, path: str, *, token: str | None = None,
                body: object = None, raw: bytes | None = None,
                content_type: str | None = None) -> tuple[int, object, float]:
        headers = {"Accept": "application/json"}
        if token:
            headers["Authorization"] = "Bearer " + token
        data = raw
        if body is not None:
            data = json.dumps(body, ensure_ascii=False).encode("utf-8")
            headers["Content-Type"] = "application/json; charset=utf-8"
        if content_type:
            headers["Content-Type"] = content_type
        request = urllib.request.Request(self.base_url + path, data=data, headers=headers, method=method)
        started = time.monotonic()
        try:
            with urllib.request.urlopen(request, timeout=min(30.0, self.remaining())) as response:
                status = response.status
                payload = response.read(2_000_001)
        except urllib.error.HTTPError as error:
            status = error.code
            payload = error.read(2_000_001)
        except (urllib.error.URLError, TimeoutError, OSError) as error:
            raise SmokeFailure(f"Connexion impossible pendant {self.current_check} : {self.redact(error)}") from None
        if len(payload) > 2_000_000:
            raise SmokeFailure("Réponse HTTP anormalement volumineuse (> 2 Mo).")
        if not payload:
            value: object = None
        else:
            try:
                value = json.loads(payload.decode("utf-8"))
            except (ValueError, UnicodeError):
                value = {"non_json_response": True}
        return status, value, time.monotonic() - started

    def status(self, response: tuple[int, object, float], expected: int) -> object:
        status, payload, _elapsed = response
        if status != expected:
            detail = ""
            if isinstance(payload, dict):
                detail = str(payload.get("message") or payload.get("detail") or payload.get("error") or "")[:300]
            raise SmokeFailure(
                f"{self.current_check} : HTTP {expected} attendu, HTTP {status} reçu. {self.redact(detail)}".strip()
            )
        return payload

    def object_response(self, response: tuple[int, object, float], expected: int = 200) -> dict:
        payload = self.status(response, expected)
        self.require(isinstance(payload, dict), "Un objet JSON était attendu.")
        return payload

    def login(self, email: str, expected_role: str) -> tuple[str, str]:
        self.begin(f"Connexion {email}")
        response = self.object_response(self.request("POST", "/api/auth/login", body={
            "email": email, "password": self.password,
        }))
        token = response.get("token")
        self.require(isinstance(token, str) and len(token) > 20, "Jeton de connexion absent.")
        self.tokens.append(token)
        user = response.get("user")
        self.require(isinstance(user, dict) and user.get("role") == expected_role,
                     f"Rôle attendu : {expected_role}.")
        self.require(isinstance(user.get("id"), str) and bool(user["id"]), "Identifiant de compte absent.")
        self.passed()
        return token, user["id"]

    def graphql(self, token: str, query: str, variables: dict | None = None) -> dict:
        response = self.object_response(self.request("POST", "/graphql", token=token,
                                                     body={"query": query, "variables": variables or {}}))
        errors = response.get("errors")
        if errors:
            messages = "; ".join(str(item.get("message", "Erreur GraphQL")) for item in errors if isinstance(item, dict))
            raise SmokeFailure("GraphQL a retourné une erreur : " + self.redact(messages[:500]))
        data = response.get("data")
        self.require(isinstance(data, dict), "Champ data GraphQL absent.")
        return data

    def explanation(self, token: str, attempt_id: str, question_id: str) -> tuple[str, int]:
        path = f"/api/attempts/{attempt_id}/questions/{question_id}/explanation"
        request = urllib.request.Request(self.base_url + path, headers={
            "Accept": "text/event-stream", "Authorization": "Bearer " + token,
        })
        pieces: list[str] = []
        ended = False
        event_name = "message"
        data_lines: list[str] = []
        total_bytes = 0
        try:
            with urllib.request.urlopen(request, timeout=min(120.0, self.remaining())) as response:
                self.require(response.status == 200, f"SSE : HTTP 200 attendu, reçu {response.status}.")
                content_type = response.headers.get("Content-Type", "").lower()
                self.require(content_type.startswith("text/event-stream"), "Le serveur ne renvoie pas un flux SSE.")
                for raw_line in response:
                    self.remaining()
                    total_bytes += len(raw_line)
                    self.require(total_bytes < 1_000_000, "Flux SSE anormalement volumineux.")
                    line = raw_line.decode("utf-8").rstrip("\r\n")
                    if line == "":
                        if not data_lines:
                            event_name = "message"
                            continue
                        try:
                            value = json.loads("\n".join(data_lines))
                        except ValueError:
                            raise SmokeFailure("Un événement SSE contient un JSON invalide.") from None
                        if event_name == "token":
                            self.require(isinstance(value, dict) and isinstance(value.get("token"), str),
                                         "L'événement token ne contient pas de texte.")
                            word = value["token"]
                            self.require(re.fullmatch(r"\S+\s*", word) is not None,
                                         "Le flux n'est pas découpé mot par mot.")
                            pieces.append(word)
                        elif event_name == "done":
                            ended = True
                            break
                        elif event_name == "error":
                            raise SmokeFailure("Le serveur a émis une erreur dans le flux SSE.")
                        event_name, data_lines = "message", []
                    elif line.startswith(":"):
                        continue
                    elif line.startswith("event:"):
                        event_name = line[6:].strip()
                    elif line.startswith("data:"):
                        data = line[5:]
                        data_lines.append(data[1:] if data.startswith(" ") else data)
        except urllib.error.HTTPError as error:
            raise SmokeFailure(f"Flux SSE refusé : HTTP {error.code}.") from None
        except (urllib.error.URLError, TimeoutError, OSError, UnicodeError) as error:
            raise SmokeFailure(f"Flux SSE interrompu : {self.redact(error)}") from None
        self.require(ended, "Le flux SSE s'est fermé sans événement done.")
        self.require(len(pieces) > 1, "Le flux SSE ne contient pas plusieurs mots.")
        return "".join(pieces), len(pieces)


def has_correction_keys(value: object) -> bool:
    if isinstance(value, dict):
        return bool({"correctIndex", "explanation"}.intersection(value)) or any(
            has_correction_keys(child) for child in value.values()
        )
    if isinstance(value, list):
        return any(has_correction_keys(child) for child in value)
    return False


def multipart(course: Path, title: str) -> tuple[bytes, str]:
    boundary = "revisia-smoke-" + uuid.uuid4().hex
    content = course.read_bytes()
    prefix = (
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="title"\r\n\r\n'
        f"{title}\r\n"
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="file"; filename="cours_demo.pdf"\r\n'
        "Content-Type: application/pdf\r\n\r\n"
    ).encode("utf-8")
    return prefix + content + f"\r\n--{boundary}--\r\n".encode("ascii"), f"multipart/form-data; boundary={boundary}"


def run(scenario: Scenario, course_path: Path) -> None:
    s = scenario
    s.begin("Présence du cours PDF de démonstration")
    s.require(course_path.is_file(), f"PDF absent : {course_path}. Utiliser --course pour sélectionner un autre PDF.")
    s.require(course_path.stat().st_size <= 10 * 1024 * 1024, "Le PDF dépasse 10 Mo.")
    with course_path.open("rb") as stream:
        s.require(stream.read(5) == b"%PDF-", "Le fichier choisi ne commence pas par une signature PDF.")
    s.passed()

    teacher, teacher_id = s.login("teacher@revisia.local", "TEACHER")
    student, student_id = s.login("student01@revisia.local", "STUDENT")
    other_student, other_id = s.login("student02@revisia.local", "STUDENT")
    s.require(len({teacher_id, student_id, other_id}) == 3, "Les trois comptes doivent être distincts.")
    stamp = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%d-%H%M%S") + "-" + uuid.uuid4().hex[:6]

    s.begin("Dépôt du cours PDF par l'enseignant")
    data, content_type = multipart(course_path, "Cours de vérification " + stamp)
    course = s.object_response(s.request("POST", "/api/teacher/courses", token=teacher,
                                         raw=data, content_type=content_type), 201)
    s.require(isinstance(course.get("id"), str), "Identifiant du cours absent.")
    s.report["created"]["course_id"] = course["id"]
    s.passed()

    s.begin("Génération acceptée en arrière-plan (HTTP 202)")
    response = s.request("POST", "/api/teacher/quizzes", token=teacher, body={
        "courseId": course["id"], "title": "Quiz de vérification " + stamp,
        "difficulty": "MEDIUM", "questionCount": 5,
    })
    quiz = s.object_response(response, 202)
    s.require(isinstance(quiz.get("id"), str), "Identifiant du quiz absent.")
    quiz_id = quiz["id"]
    s.report["created"]["quiz_id"] = quiz_id
    s.report["observations"]["acknowledgement_seconds"] = round(response[2], 3)
    s.passed(f"accusé de réception en {response[2]:.2f} s")

    s.begin("Quiz non publié invisible à l'étudiant (HTTP 404)")
    s.status(s.request("GET", f"/api/quizzes/{quiz_id}", token=student), 404)
    s.passed()

    s.begin("Attente du brouillon généré")
    while True:
        quiz = s.object_response(s.request("GET", f"/api/teacher/quizzes/{quiz_id}", token=teacher))
        status = quiz.get("status")
        if status == "DRAFT":
            break
        if status == "FAILED":
            reason = s.redact(quiz.get("errorMessage") or "cause non précisée")
            raise SmokeFailure(f"La génération a échoué : {reason}. Aucun contenu n'a été publié.")
        s.require(status in {"QUEUED", "GENERATING"}, f"État inattendu pendant la génération : {status}.")
        time.sleep(min(1.0, s.remaining()))
    questions = quiz.get("questions")
    s.require(isinstance(questions, list) and len(questions) == 5, "Le brouillon doit contenir exactement cinq questions.")
    s.require(all(isinstance(q, dict) and q.get("approved") is False for q in questions),
                 "Les questions générées ne doivent pas être approuvées automatiquement.")
    s.report["generation_source"] = quiz.get("generationSource") or "non précisée"
    s.passed("source déclarée : " + s.report["generation_source"])

    s.begin("Publication sans approbation refusée (HTTP 409)")
    s.status(s.request("POST", f"/api/teacher/quizzes/{quiz_id}/publish", token=teacher), 409)
    s.passed()

    s.begin("Validation explicite des cinq questions et explications")
    for question in questions:
        question_id = question.get("id")
        s.require(isinstance(question_id, str), "Question sans identifiant.")
        approved_quiz = s.object_response(s.request(
            "POST", f"/api/teacher/quizzes/{quiz_id}/questions/{question_id}/approve", token=teacher))
        approved = next((item for item in approved_quiz.get("questions", []) if item.get("id") == question_id), None)
        s.require(approved is not None and approved.get("approved") is True, "L'approbation n'a pas été enregistrée.")
    s.passed()

    s.begin("Publication après validation de l'ensemble du quiz")
    published = s.object_response(s.request("POST", f"/api/teacher/quizzes/{quiz_id}/publish", token=teacher))
    s.require(published.get("status") == "PUBLISHED", "Le quiz n'a pas atteint l'état PUBLISHED.")
    questions = published.get("questions")
    s.require(isinstance(questions, list) and len(questions) == 5 and all(q.get("approved") is True for q in questions),
                 "Le quiz publié ne contient pas exactement cinq questions validées.")
    s.passed()

    s.begin("Catalogue des quiz publiés via GraphQL")
    catalogue = s.graphql(student, "query { publishedQuizzes { id title difficulty questionCount publishedAt } }")
    entries = catalogue.get("publishedQuizzes")
    s.require(isinstance(entries, list) and any(item.get("id") == quiz_id for item in entries),
                 "Le quiz publié est absent du catalogue GraphQL.")
    s.passed()

    s.begin("Questionnaire étudiant sans corrigé ni explication")
    student_quiz = s.object_response(s.request("GET", f"/api/quizzes/{quiz_id}", token=student))
    s.require(not has_correction_keys(student_quiz), "Le questionnaire étudiant divulgue le corrigé ou une explication.")
    student_questions = student_quiz.get("questions")
    s.require(isinstance(student_questions, list) and len(student_questions) == 5, "Questionnaire étudiant incomplet.")
    s.require({q.get("id") for q in student_questions} == {q.get("id") for q in questions},
                 "Les questions servies à l'étudiant diffèrent des questions publiées.")
    s.passed()

    s.begin("Soumission et notation serveur : 4/5, soit 16/20")
    answers = []
    for index, question in enumerate(questions):
        correct = question.get("correctIndex")
        s.require(type(correct) is int and 0 <= correct <= 3, "Corrigé enseignant invalide.")
        answers.append({"questionId": question["id"], "selectedIndex": (correct + 1) % 4 if index == 0 else correct})
    attempt = s.object_response(s.request("POST", "/api/attempts", token=student,
                                          body={"quizId": quiz_id, "answers": answers}), 201)
    s.require(attempt.get("score") == 4 and attempt.get("total") == 5
                 and isinstance(attempt.get("grade20"), (int, float))
                 and math.isclose(attempt["grade20"], 16.0, abs_tol=0.000001),
                 "La note attendue est 4 bonnes réponses sur 5, soit 16/20.")
    attempt_id = attempt.get("id")
    s.require(isinstance(attempt_id, str), "Identifiant de tentative absent.")
    s.report["created"]["attempt_id"] = attempt_id
    first_id = questions[0]["id"]
    corrections = attempt.get("answers")
    s.require(isinstance(corrections, list) and len(corrections) == 5, "Détail de correction incomplet.")
    for corrected in corrections:
        s.require(corrected.get("correct") is (corrected.get("questionId") != first_id),
                     "Le détail de correction ne correspond pas aux réponses soumises.")
    s.passed()

    s.begin("Résultat inaccessible à un autre étudiant (HTTP 404)")
    s.status(s.request("GET", f"/api/attempts/{attempt_id}", token=other_student), 404)
    s.passed()

    s.begin("Explication approuvée diffusée mot par mot via SSE")
    explanation, word_count = s.explanation(student, attempt_id, first_id)
    expected = questions[0].get("explanation")
    s.require(isinstance(expected, str) and explanation == expected.strip(),
                 "L'explication diffusée diffère de l'explication explicitement validée.")
    s.report["observations"]["sse_word_events"] = word_count
    s.passed(f"{word_count} événements token, contenu identique à l'explication validée")

    s.begin("Statistiques enseignant via GraphQL")
    data = s.graphql(teacher, """query Suivi($quizId: ID!) {
      dashboard(quizId: $quizId) {
        quizId title attempts average
        mostMissed { questionId prompt wrong total rate }
      }
    }""", {"quizId": quiz_id})
    dashboard = data.get("dashboard")
    s.require(isinstance(dashboard, dict), "Tableau de bord absent.")
    s.require(dashboard.get("attempts") == 1 and isinstance(dashboard.get("average"), (int, float))
                 and math.isclose(dashboard["average"], 16.0, abs_tol=0.000001),
                 "Le tableau de bord doit afficher une tentative et une moyenne de 16/20.")
    stats = dashboard.get("mostMissed")
    s.require(isinstance(stats, list) and len(stats) == 5, "Statistiques par question incomplètes.")
    first_stat = next((item for item in stats if item.get("questionId") == first_id), None)
    s.require(first_stat is not None and first_stat.get("wrong") == 1 and first_stat.get("total") == 1
                 and first_stat.get("rate") == 100.0,
                 "La première question doit avoir une erreur sur une réponse, soit 100 %.")
    s.require(all(item.get("wrong") == 0 for item in stats if item.get("questionId") != first_id),
                 "Les quatre autres questions ne doivent avoir aucune erreur.")
    s.passed()

    s.begin("Routes enseignant interdites à l'étudiant (HTTP 403)")
    s.status(s.request("GET", "/api/teacher/quizzes", token=student), 403)
    s.passed()


def write_report(path: Path, report: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_name(path.name + ".tmp")
    temporary.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    temporary.replace(path)


def main() -> int:
    root = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description="Vérification intégrée RévisIA (services déjà démarrés).")
    parser.add_argument("--base-url", default="http://localhost:8080", help="URL de la passerelle (défaut : %(default)s)")
    parser.add_argument("--timeout", type=float, default=300, help="Délai maximal de tout le scénario en secondes (défaut : %(default)s)")
    parser.add_argument("--course", type=Path, default=root / "exemples" / "cours_demo.pdf", help="PDF de démonstration à déposer")
    parser.add_argument("--report", type=Path, help="Chemin du compte rendu JSON, écrit aussi en cas d'échec")
    args = parser.parse_args()
    parsed = urllib.parse.urlparse(args.base_url)
    if parsed.scheme not in {"http", "https"} or not parsed.netloc or parsed.username or parsed.password or parsed.query or parsed.fragment:
        parser.error("--base-url doit être une URL HTTP(S) sans identifiants, paramètres ou fragment.")
    if not math.isfinite(args.timeout) or args.timeout <= 0:
        parser.error("--timeout doit être strictement positif et fini.")
    password = os.environ.get("DEMO_PASSWORD", "RevisIA2026!")
    scenario = Scenario(args.base_url, args.timeout, password)
    exit_code = 0
    try:
        run(scenario, args.course)
        scenario.report["status"] = "passed"
    except (SmokeFailure, OSError, ValueError, KeyError, TypeError) as error:
        message = scenario.redact(error)
        scenario.report["status"] = "failed"
        scenario.report["checks"].append({"name": scenario.current_check, "status": "failed", "details": message})
        print(f"[ÉCHEC] {scenario.current_check} : {message}", file=sys.stderr, flush=True)
        exit_code = 1
    except KeyboardInterrupt:
        scenario.report["status"] = "interrupted"
        scenario.report["checks"].append({"name": scenario.current_check, "status": "interrupted"})
        print("[ARRÊT] Vérification interrompue.", file=sys.stderr)
        exit_code = 130
    finally:
        scenario.report["finished_at"] = utc_now()
        if args.report:
            try:
                write_report(args.report, scenario.report)
                print(f"Compte rendu JSON : {args.report}")
            except OSError as error:
                print(f"Impossible d'écrire le compte rendu : {scenario.redact(error)}", file=sys.stderr)
                exit_code = exit_code or 1
    if exit_code == 0:
        print(f"\nScénario réussi : {len(scenario.report['checks'])} contrôles.")
        print("Source de génération déclarée : " + scenario.redact(scenario.report.get("generation_source", "inconnue")))
        print("Ce scénario vérifie le fonctionnement et les droits ; il n'évalue pas la qualité pédagogique du modèle.")
    return exit_code


if __name__ == "__main__":
    raise SystemExit(main())
