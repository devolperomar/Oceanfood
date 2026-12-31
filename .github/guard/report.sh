#!/usr/bin/env bash
# بلاغ واضح على الريبو لما نسخة فايربيز تتلغي من النشر
set -uo pipefail
GOOD="${1:-}"; REASONS="${2:-}"
SHA="$(git rev-parse HEAD)"
SHORT="$(git rev-parse --short HEAD)"
AUTHOR="$(git log -1 --format='%an')"
RUN="${GITHUB_SERVER_URL:-https://github.com}/${GITHUB_REPOSITORY:-devolperomar/Oceanfood}/actions/runs/${GITHUB_RUN_ID:-0}"
TITLE="⚠️ حارس الموقع: رفعة فيها نسخة فايربيز — الموقع اتحمى"

{
  echo "## رفعة على main فيها صفحة فايربيز قديمة"
  echo
  echo "- الكوميت: \`$SHORT\` ($AUTHOR)"
  echo "- السبب: $REASONS"
  echo "- اللي اتنشر بدل منها: آخر نسخة سوبابيز سليمة \`${GOOD:0:7}\`"
  echo "- الموقع شغال على سوبابيز زي ما هو، ومفيش أي دقيقة اشتغل على فايربيز."
  echo
  echo "### اللي محتاج يتعمل"
  echo "أي تعديل حقيقي كان في الرفعة دي على \`index.html\` لازم يترجع يدوي فوق نسخة سوبابيز — الفرق تحت بيوضح هو غيّر إيه."
  echo "نسخة index.html في main لسه هي القديمة (مش بنعمل push تلقائي عشان ما نبوّظش شغل حد)، فالملف محتاج يتصلح في الريبو."
  echo
  echo "<details><summary>الفرق بين نسخة الرفعة والنسخة السليمة (index.html)</summary>"
  echo
  echo '```diff'
  if [ -n "$GOOD" ]; then git diff "$GOOD" HEAD -- index.html | head -c 6000; fi
  echo
  echo '```'
  echo
  echo "</details>"
  echo
  echo "سجل التشغيل: $RUN"
} > /tmp/body.md

N="$(gh issue list --state open --search 'in:title "حارس الموقع"' --json number -q '.[0].number' 2>/dev/null || true)"
if [ -n "$N" ]; then
  gh issue comment "$N" --body-file /tmp/body.md && echo "اتضاف تعليق على البلاغ #$N"
else
  gh issue create --title "$TITLE" --body-file /tmp/body.md --assignee devolperomar && echo "اتفتح بلاغ جديد"
fi
