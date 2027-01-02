#!/usr/bin/env bash
# Was this version checked in full? Used before a release (.github/workflows/build.yml).
#
#   tools/firelight-checked.sh <commit>
#
# Yes, when the job "pictures" of that commit passed: it only does when all machines passed and every test ran once. A run with [only <class>]
# doesn't count. For a merge into master the merged commit counts too, when the merge changed nothing in it.
set -u
REPO=repos/${GITHUB_REPOSITORY:-robsretroroom/cauldron_emulator}
COMMIT=$(gh api "$REPO/commits/$1") || exit 1
TREE=$(jq -r .commit.tree.sha <<< "$COMMIT")
for sha in $(jq -r '.sha, .parents[1].sha // empty' <<< "$COMMIT"); do
  THIS=$(gh api "$REPO/commits/$sha") || exit 1
  [ "$(jq -r .commit.tree.sha <<< "$THIS")" = "$TREE" ] || continue
  if jq -r .commit.message <<< "$THIS" | grep -qE '\[only [A-Za-z0-9_]+\]'; then echo "$sha ran only some of the tests"; continue; fi
  # the newest one that wasn't left out: on a release branch the job stands there too, as skipped
  SAID=$(gh api "$REPO/commits/$sha/check-runs?check_name=pictures&filter=all&per_page=100" --jq '[.check_runs[]|select(.conclusion!="skipped")]|sort_by(.started_at)|last|.conclusion // .status // "no check"') || exit 1
  echo "$sha: $SAID"
  [ "$SAID" = success ] && exit 0
done
echo "::error::$1 has no full check that passed, so it is not released"
exit 1
