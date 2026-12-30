#!/usr/bin/env bash
# For a chat: the result of the full check of a commit, from GitHub Actions.
#
#   tools/chat-check.sh <commit> <empty folder>
#
# Waits at most 9 minutes for the job "pictures" (about 25 from the push; just call it again), then prints the tests, every
# failure and every changed picture, and puts the pictures of this run into the folder.
set -u
REPO=repos/robsretroroom/cauldron_emulator
SHA=$(git rev-parse "$1") || exit 2
OUT=$2
HERE=$(cd "$(dirname "$0")" && pwd)
RUN=$(gh api "$REPO/actions/runs?head_sha=$SHA" --jq '.workflow_runs[0].id // empty')
[ -n "$RUN" ] || { echo "No run for $SHA yet: is it pushed, without [skip ci], and does pull request 1 have no conflict with master?"; exit 2; }
for _ in $(seq 1 18); do
  JOB=$(gh api "$REPO/actions/runs/$RUN/jobs" --jq '.jobs[]|select(.name=="pictures" and .status=="completed")|.id')
  [ -n "$JOB" ] && break
  sleep 30
done
[ -n "$JOB" ] || { echo "Still running (run $RUN)"; exit 3; }
mkdir -p "$OUT"
gh api "$REPO/actions/jobs/$JOB/logs" > "$OUT.log"
grep -E 'FIRETEST|Z e: |refused|FIRELIGHT |FIRECHANGE| FAILED' "$OUT.log" | cut -c30-420
python3 "$HERE/firelight-pictures.py" decode "$OUT.log" "$OUT" cauldron
gh api "$REPO/actions/runs/$RUN/jobs" --jq '.jobs[]|[.name,.status,.conclusion]|@tsv'
