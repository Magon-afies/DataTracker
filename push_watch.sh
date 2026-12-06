#!/data/data/com.termux/files/usr/bin/bash
set -e

MSG="${1:-Update DataTracker}"

if ! command -v gh >/dev/null 2>&1; then
  echo "GitHub CLI ('gh') is not installed. Install with: pkg install gh && gh auth login"
  exit 1
fi

git add -A
if ! git diff --cached --quiet; then
  git commit -m "$MSG"
else
  echo "No new changes to commit; pushing existing commits if any..."
fi

git push

echo "Waiting for GitHub Actions workflow to start..."
sleep 4

RUN_ID=""
for i in $(seq 1 15); do
  RUN_ID=$(gh run list -L 1 --json databaseId --jq '.[0].databaseId' 2>/dev/null || true)
  if [ -n "$RUN_ID" ]; then
    break
  fi
  sleep 2
done

if [ -z "$RUN_ID" ]; then
  echo "Could not find a triggered workflow run yet. Check: gh run list -L 5"
  exit 1
fi

echo "Watching run #$RUN_ID..."
set +e
gh run watch "$RUN_ID" --exit-status
STATUS=$?
set -e

echo "=========================================="
if [ "$STATUS" -eq 0 ]; then
  echo "BUILD SUCCEEDED (Run #$RUN_ID)"
  gh run view "$RUN_ID" --json conclusion,url,displayTitle --jq '"Title: \(.displayTitle)\nStatus: \(.conclusion)\nURL: \(.url)"'
else
  echo "BUILD FAILED (Run #$RUN_ID) — Failed logs:"
  echo "=========================================="
  gh run view "$RUN_ID" --log-failed | grep -E "e: |error:|FAILURE:|Unresolved|Mismatch|cannot find|expecting|Execution failed|Caused by:|What went wrong" | tail -n 80 || gh run view "$RUN_ID" --log-failed | tail -n 80
fi
