#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

fail() { printf '\nERREUR : %s\n' "$1" >&2; exit 1; }
printf 'RévisIA - mode démonstration, sans appel à un modèle IA.\n\n'
command -v docker >/dev/null 2>&1 || fail 'Docker est introuvable. Installez Docker, puis relancez ce fichier.'
docker compose version >/dev/null 2>&1 || fail 'Docker Compose est indisponible. Vérifiez votre installation de Docker.'
docker info >/dev/null 2>&1 || fail 'Docker ne répond pas. Démarrez Docker Desktop (ou le service Docker sous Linux), attendez qu’il soit prêt, puis relancez.'
command -v python3 >/dev/null 2>&1 || fail 'Python 3 est introuvable. Installez Python 3, puis relancez ce fichier.'
python3 -c 'import sys; sys.exit(sys.version_info.major != 3)' >/dev/null 2>&1 || fail 'La commande python3 doit lancer Python 3.'

python3 scripts/setup.py || fail 'La préparation de la configuration a échoué. Consultez le message ci-dessus.'
printf 'Construction et démarrage des services. Le premier lancement peut prendre plusieurs minutes.\n'
docker compose -f compose.yml -f compose.demo.yml up --build -d || fail 'Le démarrage a échoué. Consultez le message Docker ci-dessus.'
printf '\nDémarrage lancé. Ouvrez http://localhost:4200\nSi la page ne répond pas encore, attendez la fin du démarrage des services.\n'
