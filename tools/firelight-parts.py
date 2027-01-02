#!/usr/bin/env python3
"""
Which machine runs which Firelight tests, and whether in the end every one ran once. Used by .github/workflows/build.yml.

  firelight-parts.py plan "<commit message>"    the machines of this run, for $GITHUB_OUTPUT. A full run stops here already when a class
                                                is on no machine or on two.
  firelight-parts.py list <part>                what that machine runs, a line for each of its lists: classes, and the single tests of a class in halves
  firelight-parts.py collect <parts> <folder>   after the run: the pictures of all machines in one folder
  firelight-parts.py check <parts> [<class>…]   after the run: a FIRETEST line for every class, the failed tests with why, and the sum.
                                                Every test that stands in the source must have run exactly once and passed. With classes
                                                (a run with [only <class>]) only theirs.
  firelight-parts.py report <folder> <class>    the same lines for one class in a chat's workspace, where perhaps only one of its tests ran

<parts> has a folder for every machine, with its reports in tests/ and its pictures in pictures/.
"""
import collections, glob, json, os, re, shutil, sys
import xml.etree.ElementTree as ET

# Three machines, shared out by the seconds of 2 January 2027 (they stand in the FIRETEST lines). "WaysTest 1/2" is the first half of its
# tests, every second one by name; the other half has to stand on another machine. Gradle deals a machine's classes out to four processes
# in turn, by name, so the 1st and the 5th run one after the other: keep that in mind when you move one.
# A new class: put it on the machine that is done first. Halve one only when its machine takes more than 15 minutes.
# A machine has one list, and machine 3 a second one that runs after it: the tests that draw nothing, half a minute together.
PARTS = {
    1: [['ActionsTest', 'RoundTest', 'SettingsShotsTest', 'SetupStepsTest', 'WaysTest 2/2', 'Round33Test 2/2', 'WindowsTest', 'WindowsUseTest 2/2']],
    2: [['FitsTest 2/2', 'GameShotsTest', 'LibraryShotsTest', 'Round32Test 2/2', 'SetupShotsTest', 'WaysTest 1/2', 'WindowsUseTest 1/2']],
    3: [['DecidedTest', 'FitsTest 1/2', 'MenusTest', 'Round32Test 1/2', 'Round33Test 1/2'], ['BackupTest', 'KeysTest', 'PicturesTest', 'ProgressTest', 'UpdatesTest']],
}
# Draws the building blocks for [screens] on the branch "cauldron" and checks nothing: never part of the full check.
NOT_HERE = {'ScreensTest'}

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def source():
    """Every test class of the project with its tests, as they stand in the source."""
    found = {}
    for path in sorted(glob.glob(ROOT + '/*/src/test*/**/*', recursive=True) + glob.glob(ROOT + '/*/src/androidTest*/**/*', recursive=True)):
        if not path.endswith(('.kt', '.java')) or os.path.relpath(path, ROOT).split('/')[0] in ('firelight_kit', 'lemuroid-cores'): continue
        # without the comments, but "//" in a text in quotes is none
        raw = open(path).read()
        text = re.sub(r'(""".*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])\')|/\*.*?\*/|//[^\n]*', lambda m: m.group(1) or '', raw, flags=re.S)
        classes = [(m.start(), m.group(2), m.group(1)) for m in re.finditer(r'^((?:(?:public|internal|private|open|abstract|final|data) )*)class (\w+)', text, re.M)]
        for m in re.finditer(r'@(?:org\.junit\.)?Test\b(?:\([^)]*\))?\s+(?:@[\w.]+(?:\((?:[^()]|\([^()]*\))*\))?\s+)*(?:(?:public|open|override) )*(?:fun|void)\s+(`[^`]+`|\w+)', text):
            at = [c for c in classes if c[0] < m.start()][-1]
            if 'abstract' in at[2]: sys.exit(f'{path}: a test in the abstract class {at[1]} would run once for every class below it; firelight-parts.py can\'t count that')
            tests = found.setdefault(at[1], [])
            if m.group(1).strip('`') in tests: sys.exit(f'{path}: {at[1]}.{m.group(1)} stands there twice')
            tests.append(m.group(1).strip('`'))
        # counted a second way, line by line, so nothing gets lost in here without a word
        marks = len(re.findall(r'^(?!\s*(?://|\*|/\*)).*@(?:org\.junit\.)?Test\b', raw, re.M))
        here = sum(len(found.get(c[1], [])) for c in classes)
        if marks != here: sys.exit(f'{path}: {marks} times @Test, but {here} tests read: firelight-parts.py doesn\'t understand one of them')
    return found


def share(entry, tests):
    """The tests an entry of PARTS stands for."""
    name, _, half = entry.partition(' ')
    if not half: return name, sorted(tests.get(name, []))
    n, of = map(int, half.split('/'))
    return name, sorted(tests.get(name, []))[n - 1::of]


def wrong(tests):
    """What is wrong with PARTS: a class on no machine, on two, or one that isn't there any more."""
    where = collections.Counter()
    for lists in PARTS.values():
        for e in sum(lists, []):
            name, own = share(e, tests)
            if name not in tests: yield f'{name} is on a machine, but there is no such class'
            where.update((name, t) for t in own)
    for name, own in sorted(tests.items()):
        if name in NOT_HERE: continue
        none, twice = [t for t in own if not where[name, t]], [t for t in own if where[name, t] > 1]
        if none: yield f'{name} is on no machine' + ('' if len(none) == len(own) else f' with {len(none)} of its tests')
        if twice: yield f'{name} is on two machines' + ('' if len(twice) == len(own) else f' with {len(twice)} of its tests')


def only(message):
    # only letters, digits and _ get through: the message is a text anybody could have written
    return sorted(set(re.findall(r'\[only ([A-Za-z0-9_]+)\]', message)))


def plan(message):
    some = only(message)
    bad = [] if some else list(wrong(source()))
    for b in bad: print(f'::error::{b} (PARTS in tools/firelight-parts.py)', file=sys.stderr)
    print('only=' + ' '.join(some))
    print('parts=' + json.dumps(['only'] if some else sorted(PARTS)))
    sys.exit(1 if bad else 0)


def listed(part):
    tests = source()
    for entries in PARTS[int(part)]:
        print(' '.join(' '.join(f'{name}.{t}' for t in own) if ' ' in e else name for e in entries for name, own in [share(e, tests)]))


def collect(parts, folder):
    os.makedirs(folder, exist_ok=True)
    drawn = {}
    for p in sorted(glob.glob(parts + '/*/pictures/*.png')):
        n, machine = os.path.basename(p), p.split('/')[-3]
        if n in drawn: sys.exit(f'::error::{n} was drawn on two machines: {drawn[n]} and {machine}')
        drawn[n] = machine
        shutil.copy(p, folder)
    print(f'{len(drawn)} pictures: ' + ', '.join(f'{n} from {m}' for m, n in sorted(collections.Counter(drawn.values()).items())))


def check(parts, some, whole=True):
    tests, bad, ran = source(), 0, collections.defaultdict(list)
    for p in sorted(glob.glob(parts + '/*/tests/TEST-*.xml') if whole else glob.glob(f'{parts}/TEST-*.{some[0]}.xml')):
        suite = ET.parse(p).getroot()
        ran[suite.get('name').split('.')[-1]].append((p.split('/')[-3], suite))
    if not some:
        for b in wrong(tests): print(f'FIRETEST {b}'); bad += 1
    wanted = some or sorted(set(tests) - NOT_HERE)
    for name in sorted(set(ran) - set(wanted)): print(f'FIRETEST {name}: RAN, BUT SHOULD NOT'); bad += 1
    total = 0
    for name in wanted:
        if name not in ran:
            print(f'FIRETEST {name}: DID NOT RUN'); bad += 1
            continue
        cases = [c for _, s in ran[name] for c in s.findall('testcase')]
        times = collections.Counter(c.get('name') for c in cases)
        failed = [c for c in cases if c.find('failure') is not None or c.find('error') is not None]
        skipped = [c for c in cases if c.find('skipped') is not None]
        # by name against the source: none left out, none twice, none that nobody knows
        out, twice, strange = sorted(set(tests.get(name, [])) - set(times)) if whole else [], sorted(n for n, k in times.items() if k > 1), sorted(set(times) - set(tests.get(name, [])))
        total += len(cases)
        bad += len(failed) + len(skipped) + len(out) + len(twice) + len(strange) + (0 if cases else 1)
        where = ' and '.join(f'{float(s.get("time", 0)):.0f} s ({m.replace("firelight-part-", "machine ")})' for m, s in ran[name])
        print(f'FIRETEST {name}: {len(cases)} run, {len(failed)} failed, {len(skipped)} skipped, {where}')
        for what, names in (('DID NOT RUN', out), ('RAN TWICE', twice), ('NOT IN THE SOURCE', strange)):
            if names: print(f'FIRETEST   {what}: ' + ', '.join(f'{name}.{n}' for n in names[:20]) + (' …' if len(names) > 20 else ''))
        for c in failed:
            why = c.find('failure') if c.find('failure') is not None else c.find('error')
            text = (why.text or '').strip().split('\n')
            print(f'FIRETEST   FAILED {name}.{c.get("name")}: {(why.get("message") or text[0])[:600]}')
            # where in Cauldron's own code
            for line in [t for t in text if 'app.hearth.cauldron' in t or 'app.flint' in t][:4]: print('FIRETEST     ' + line.strip())
            # an error, not a check that said no: also where it broke, which is often not in Cauldron's code
            if 'AssertionError' not in text[0]:
                for line in [t for t in text if t.strip().startswith(('at ', 'Caused by'))][:12]: print('FIRETEST     broke ' + line.strip())
    print(f'FIRETEST all: {total} run in {len(wanted)} classes, ' + ('everything passed' if not bad else f'{bad} NOT PASSED'))
    summary = os.environ.get('GITHUB_STEP_SUMMARY')
    if summary:
        with open(summary, 'a') as s: s.write(f'### Firelight tests\n\n{total} run in {len(wanted)} classes, ' + ('everything passed' if not bad else f'**{bad} not passed**') + '.\n\n')
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    what, *more = sys.argv[1:] or ['']
    if what == 'plan' and len(more) == 1: plan(more[0])
    elif what == 'list' and len(more) == 1: listed(more[0])
    elif what == 'collect' and len(more) == 2: collect(*more)
    elif what == 'check' and more: check(more[0], more[1:])
    elif what == 'report' and len(more) == 2: check(more[0], more[1:], whole=False)
    else: sys.exit(__doc__)
