#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail
PROJECT="$HOME/meusaldo-v0.1"
SOURCE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/settings.blade.php"
TARGET="$PROJECT/resources/views/settings/index.blade.php"

[ -f "$PROJECT/artisan" ] || { echo 'ERRO: não encontrei o projecto MeuSaldo em ~/meusaldo-v0.1'; exit 1; }
[ -f "$TARGET" ] || { echo 'ERRO: ficheiro de Definições não encontrado'; exit 1; }
[ -f "$SOURCE" ] || { echo 'ERRO: patch incompleto'; exit 1; }
if ! grep -q 'Bloqueio da aplicação temporariamente desactivado' "$TARGET" \
    && ! grep -q 'meusaldo-native-security' "$TARGET"; then
  echo 'ERRO: instala primeiro a correcção v0.7.1; este patch não substitui versões desconhecidas.'
  exit 1
fi
if grep -q 'meusaldo-native-security' "$TARGET"; then
  echo 'MeuSaldo Android v0.8: a ligação da biometria já foi aplicada.'
  exit 0
fi
BACKUP="$HOME/meusaldo_backups/android-v0.8-$(date +%Y%m%d-%H%M%S)"
mkdir -p "$BACKUP"
cp -p "$TARGET" "$BACKUP/settings.index.blade.php"
cp "$SOURCE" "$TARGET"
cd "$PROJECT"
php artisan view:clear || true
printf '\nDefinições actualizadas. Backup guardado em %s\n' "$BACKUP"
printf 'Não foram alterados .env, passwords, contas nem base de dados.\n'
