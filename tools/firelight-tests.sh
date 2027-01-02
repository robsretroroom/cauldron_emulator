#!/usr/bin/env bash
# Runs Cauldron's Firelight tests on the build machine (.github/workflows/build.yml, the job "pictures").
#
#   tools/firelight-tests.sh "<commit message>"
#
# The full check: the fourteen classes with the pictures at the same time, then the tests that draw nothing.
# With [only <class>] in the commit message just that class (several are possible: [only BackupTest] [only GameShotsTest]).
# Ends with a line for every class (FIRETEST) and fails when a test failed or a class did not run.
set -u
PICTURES="ActionsTest DecidedTest FitsTest GameShotsTest LibraryShotsTest MenusTest Round32Test RoundTest SettingsShotsTest SetupShotsTest SetupStepsTest WaysTest WindowsTest WindowsUseTest"
OTHERS="BackupTest KeysTest PicturesTest ProgressTest UpdatesTest"
# only letters, digits and _ get through: the message is a text anybody could have written
ONLY=$(printf '%s' "${1:-}" | grep -oE '\[only [A-Za-z0-9_]+\]' | sed -E 's/^\[only (.*)\]$/\1/' | sort -u | tr '\n' ' ')
RESULTS=build/firelight-tests
rm -rf "$RESULTS" && mkdir -p "$RESULTS"

library() { ls "$HOME"/.m2/repository/org/robolectric/android-all-instrumented/*/*.jar > /dev/null 2>&1; }

run() {
  local args=() c code=1 try
  for c in "$@"; do args+=(--tests "app.hearth.cauldron.$c"); done
  for try in 1 2 3; do
    # --rerun: a result kept from an earlier run would bring no pictures
    ./gradlew -Pfirelight=true testFreeDynamicReleaseUnitTest --rerun "${args[@]}" --stacktrace
    code=$?
    # its server sometimes refuses the library the tests run on: then nothing was tested, and the same is tried again
    if [ $code -eq 0 ] || library || [ "$*" = "ProgressTest" ] || [ $try -eq 3 ]; then break; fi
    echo "The download of the test library was refused (try $try): again in a minute"
    sleep 60
  done
  for c in "$@"; do cp lemuroid-app/build/test-results/testFreeDynamicReleaseUnitTest/TEST-app.hearth.cauldron."$c".xml "$RESULTS/" 2> /dev/null || true; done
  return $code
}

failed=0
if [ -n "$ONLY" ]; then
  echo "Only: $ONLY"
  # shellcheck disable=SC2086
  run $ONLY || failed=1
  python3 tools/firelight-results.py "$RESULTS" $ONLY || failed=1
else
  # shellcheck disable=SC2086
  run $PICTURES || failed=1
  # shellcheck disable=SC2086
  run $OTHERS || failed=1
  # shellcheck disable=SC2086
  python3 tools/firelight-results.py "$RESULTS" $PICTURES $OTHERS || failed=1
fi
exit $failed
