#!/usr/bin/env python3
"""Crée la configuration locale de démonstration, sans écraser un fichier existant."""
from pathlib import Path
import secrets
import os

root = Path(__file__).resolve().parents[1]
path = root / '.env'
if path.exists():
    print('.env existe déjà : configuration conservée.')
else:
    content = '\n'.join([
        '# Configuration locale. Ne jamais publier ce fichier.',
        f'JWT_SECRET={secrets.token_hex(32)}',
        f'SERVICE_TOKEN={secrets.token_hex(32)}',
        f'PG_ADMIN_PASSWORD={secrets.token_hex(24)}',
        f'APP_DB_PASSWORD={secrets.token_hex(24)}',
        'DEMO_PASSWORD=RevisIA2026!',
        'SEED_DEMO=true',
        'AI_MODE=ollama',
        'OLLAMA_MODEL=qwen2.5:3b',
        'FRONTEND_PORT=4200',
        '',
    ])
    path.write_text(content, encoding='utf-8')
    os.chmod(path, 0o600)
    print('.env créé avec des secrets aléatoires. Mode IA : ollama.')
print('Lancement : docker compose up --build -d')
print('Démonstration sans modèle : docker compose -f compose.yml -f compose.demo.yml up --build -d')
