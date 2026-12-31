#!/usr/bin/env bash
# تجهيز مجلد النشر: كل الملفات زي ما هي، ولو index.html بايظ بيتحط مكانه آخر نسخة سليمة
set -euo pipefail
BAD="${2:-false}"
GOOD="${1:-}"

rm -rf _site && mkdir -p _site
shopt -s dotglob nullglob
for p in *; do
  case "$p" in .git|.github|_site) continue;; esac
  cp -a "$p" _site/
done

if [ "$BAD" = "true" ]; then
  if [ -z "$GOOD" ]; then
    echo "::error title=مفيش نسخة سليمة::index.html بايظ ومفيش نسخة سوبابيز قديمة ننشرها — النشر اتوقف"
    exit 1
  fi
  git show "$GOOD:index.html" > _site/index.html
  echo "index.html اتستبدل بنسخة $GOOD (النسخة البايظة اتشالت من النشر بس)"
fi

echo "ملفات النشر:"; ls -a _site
echo "فحص نهائي: firebase=$(grep -ciE 'firebase|firestore' _site/index.html || true) supabase=$(grep -ci 'supabase' _site/index.html || true)"
