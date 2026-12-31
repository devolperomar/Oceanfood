#!/usr/bin/env bash
# فحص index.html: لازم يكون نسخة سوبابيز ومفيهوش أي كود فايربيز
set -uo pipefail

out() { if [ -n "${GITHUB_OUTPUT:-}" ]; then echo "$1=$2" >> "$GITHUB_OUTPUT"; else echo "out: $1=$2"; fi; }

check_file() {
  local f="$1" reasons=()
  if [ ! -s "$f" ]; then echo "missing"; return; fi
  grep -qiE 'firebase|firestore' "$f" && reasons+=("firebase")
  grep -qi 'supabase' "$f" || reasons+=("no-supabase")
  grep -q 'irqxfkjjcaudysdkilss' "$f" || reasons+=("no-project-ref")
  grep -qi '<html' "$f" || reasons+=("not-html")
  local IFS=,
  echo "${reasons[*]:-}"
}

REASONS="$(check_file index.html)"
if [ -z "$REASONS" ]; then
  echo "OK: index.html نسخة سوبابيز ومفيش فايربيز"
  out bad false; out reasons ""; out good_sha ""
  exit 0
fi

echo "BAD: index.html فيه مشكلة: $REASONS"
echo "— إشارات فايربيز في الملف: $(grep -ciE 'firebase|firestore' index.html || true)"
echo "— إشارات سوبابيز: $(grep -ci 'supabase' index.html || true)"
echo "— مشروع سوبابيز مذكور: $(grep -c 'irqxfkjjcaudysdkilss' index.html || true)"

HEAD_SHA="$(git rev-parse HEAD)"
GOOD=""
for sha in $(git log --format=%H -- index.html); do
  [ "$sha" = "$HEAD_SHA" ] && continue
  tmp="$(mktemp)"
  if git show "$sha:index.html" > "$tmp" 2>/dev/null && [ -z "$(check_file "$tmp")" ]; then
    GOOD="$sha"; rm -f "$tmp"; break
  fi
  rm -f "$tmp"
done

echo "— آخر نسخة سليمة: ${GOOD:-مفيش}"
out bad true; out reasons "$REASONS"; out good_sha "$GOOD"
