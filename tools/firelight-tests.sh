#!/usr/bin/env bash
# Runs Cauldron's Firelight tests on one build machine (.github/workflows/build.yml, the job "tests").
#
#   tools/firelight-tests.sh <part>               what tools/firelight-parts.py gives that machine in the full check
#   tools/firelight-tests.sh only <class> [...]   just these classes, from [only <class>] in the commit message
#
# The reports go into build/firelight-tests. What they say, and whether every test ran, is read from all machines together at the end (the job "pictures").
set -u
RESULTS=build/firelight-tests
rm -rf "$RESULTS" && mkdir -p "$RESULTS"

library() { ls "$HOME"/.m2/repository/org/robolectric/android-all-instrumented/*/*.jar > /dev/null 2>&1; }

# one list: classes, or Class.test for a single test
run() {
  local args=() c code=1 try
  # "Play" in what Gradle is asked for makes lemuroid-app/build.gradle.kts build the Google Play version: a test's name must not do that.
  # The star stands for the "a"; should it ever fit a second test, the last step of the check says so
  for c in "$@"; do args+=(--tests "app.hearth.cauldron.${c//Play/Pl*y}"); done
  for try in 1 2 3; do
    # --rerun: a result kept from an earlier run would bring no pictures
    ./gradlew -Pfirelight=true testFreeDynamicReleaseUnitTest --rerun "${args[@]}" --stacktrace
    code=$?
    # its server sometimes refuses the library the tests run on: then nothing was tested, and the same is tried again
    if [ $code -eq 0 ] || library || [ "$*" = "ProgressTest" ] || [ $try -eq 3 ]; then break; fi
    echo "The download of the test library was refused (try $try): again in a minute"
    sleep 60
  done
  cp lemuroid-app/build/test-results/testFreeDynamicReleaseUnitTest/TEST-*.xml "$RESULTS/" 2> /dev/null || true
  return $code
}

failed=0
if [ "$1" = only ]; then
  shift
  run "$@" || failed=1
else
  LISTS=$(python3 tools/firelight-parts.py list "$1") || exit 1
  while read -r -a list <&3; do
    echo "Machine $1: ${#list[@]} classes and single tests"
    run "${list[@]}" || failed=1
  done 3<<< "$LISTS"
fi
exit $failed
