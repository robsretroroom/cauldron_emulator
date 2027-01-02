#!/usr/bin/env bash
# For a chat: compiles Cauldron and its tests in the workspace, where the Gradle plugin portal can't be reached. It works in a
# copy beside the repo (../cauldron_local) with a few build files changed; the repo itself stays as it is. About 4 minutes, the
# first time longer. It finds what doesn't compile, and with a name it runs single tests: a minute instead of 15 on GitHub.
#
#   ANDROID_HOME=<sdk> tools/chat-compile.sh                                 compiles
#   ANDROID_HOME=<sdk> tools/chat-compile.sh 'WindowsTest.setupLineLook411'  runs that test (WindowsTest: the whole class)
#
# Needs Java 17 and an Android SDK outside the repo (platforms;android-35 and build-tools;34.0.0). Paul has
# accepted Google's licence for the SDK (see CLAUDE.md). Maven sometimes answers 429 (too many requests): the same again a little later. The tests
# also need org.robolectric:android-all-instrumented:14-robolectric-10818077-i6 (jar, pom and their .sha512) in ~/.m2/repository:
# fetch it with curl from repo.maven.apache.org, the test run itself doesn't get through the proxy.
set -eu
export FROM=$(cd "$(dirname "$0")/.." && pwd)
export COPY=$(dirname "$FROM")/cauldron_local
: "${ANDROID_HOME:?the Android SDK, outside the repo}"
export ANDROID_SDK_ROOT=$ANDROID_HOME
[ -d /usr/lib/jvm/java-17-openjdk-amd64 ] && export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
mkdir -p "$COPY"
python3 - <<'P'
import filecmp, os, re, shutil, subprocess
S, L = os.environ['FROM'], os.environ['COPY']
def files(at, *more): return subprocess.check_output(['git', 'ls-files', *more], cwd=at, text=True).split('\n')
want = {x for x in files(S, '-co', '--exclude-standard') if x and os.path.isfile(S + '/' + x) and not x.startswith('docs/firelight-pictures')}
want |= {'firelight_kit/' + x for x in files(S + '/firelight_kit') if x}
changed = {'buildSrc/build.gradle.kts', 'build.gradle.kts', 'settings.gradle.kts', 'lemuroid-app/build.gradle.kts'}
for x in want:
    a, b = S + '/' + x, L + '/' + x
    if x in changed or not os.path.exists(b) or not filecmp.cmp(a, b, False):
        os.makedirs(os.path.dirname(b), exist_ok=True); shutil.copy(a, b)
for r in ('lemuroid-app/src', 'retrograde-app-shared/src'):
    for d, _, fs in os.walk(L + '/' + r):
        for n in fs:
            if os.path.relpath(d + '/' + n, L) not in want: os.remove(d + '/' + n)
def edit(name, f):
    p = L + '/' + name; s = open(p).read(); open(p, 'w').write(f(s))
open(L + '/buildSrc/build.gradle.kts', 'w').write('''buildscript {
    repositories { mavenCentral() }
    dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.24") }
}
apply(plugin = "org.jetbrains.kotlin.jvm")
repositories { mavenCentral() }
''')
def root(s):
    s = re.sub(r'\n    id\("(com.github.ben-manes.versions|org.jlleitschuh.gradle.ktlint|com.android.test)"\)[^\n]*', '', s)
    return re.sub(r'\n[^\n]*apply\(plugin = "org.jlleitschuh.gradle.ktlint"\)', '', s)
edit('build.gradle.kts', root)
def settings(s):
    s = s.replace('        gradlePluginPortal()\n        google()', '        google()\n        mavenCentral()')
    s = s.replace('    ":lemuroid-app-ext-play",\n', '').replace(',\n    ":baselineprofile"', '')
    return s.replace('pluginManagement {', '''pluginManagement {
    resolutionStrategy {
        eachPlugin {
            val id = requested.id.id
            if (id == "org.jetbrains.kotlin.plugin.compose") useModule("org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.0.21")
            else if (id == "org.jetbrains.kotlin.plugin.serialization") useModule("org.jetbrains.kotlin:kotlin-serialization:2.0.21")
            else if (id.startsWith("org.jetbrains.kotlin.") || id == "kotlin-android" || id == "kotlin-kapt" || id == "kotlin-parcelize") useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.21")
        }
    }''')
edit('settings.gradle.kts', settings)
edit('lemuroid-app/build.gradle.kts', lambda s: s.replace('    id("androidx.baselineprofile")\n', '').replace('    "baselineProfile"(project(":baselineprofile"))\n', '').replace('    "playImplementation"(project(":lemuroid-app-ext-play"))\n', ''))
P
cd "$COPY"
code=0
what=(:lemuroid-app:compileFreeDynamicReleaseUnitTestKotlin)
[ -n "${1:-}" ] && what=(testFreeDynamicReleaseUnitTest --tests "app.hearth.cauldron.$1")
sh ./gradlew -Pfirelight=true "${what[@]}" --no-configuration-cache --max-workers=1 --no-parallel \
  -Dorg.gradle.jvmargs="-Xmx4g -Dfile.encoding=UTF-8" -Pkotlin.compiler.execution.strategy=in-process > compile.log 2>&1 || code=$?
grep -E '^e:|FAILED|went wrong|429|BUILD' compile.log | cut -c1-260 | head -40
[ -n "${1:-}" ] && { python3 "$FROM/tools/firelight-parts.py" report lemuroid-app/build/test-results/testFreeDynamicReleaseUnitTest "${1%%.*}" || true; }
exit $code
