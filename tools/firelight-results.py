#!/usr/bin/env python3
"""
What the Firelight tests said, from their own reports: one FIRETEST line for every class, the failed tests with why, and
the sum. Fails when a test failed, was skipped, or when a class that should have run has no report.

  firelight-results.py <folder with the reports> <class> [<class> ...]
"""
import os, sys
import xml.etree.ElementTree as ET

folder, wanted = sys.argv[1], sys.argv[2:]
total, bad = 0, 0
for name in wanted:
    path = os.path.join(folder, f'TEST-app.hearth.cauldron.{name}.xml')
    if not os.path.exists(path):
        print(f'FIRETEST {name}: DID NOT RUN')
        bad += 1
        continue
    suite = ET.parse(path).getroot()
    cases = suite.findall('testcase')
    failed = [c for c in cases if c.find('failure') is not None or c.find('error') is not None]
    skipped = [c for c in cases if c.find('skipped') is not None]
    total += len(cases)
    bad += len(failed) + len(skipped) + (0 if cases else 1)
    print(f'FIRETEST {name}: {len(cases)} run, {len(failed)} failed, {len(skipped)} skipped, {float(suite.get("time", 0)):.0f} s')
    for c in failed:
        why = c.find('failure') if c.find('failure') is not None else c.find('error')
        text = (why.text or '').strip().split('\n')
        print(f'FIRETEST   FAILED {name}.{c.get("name")}: {(why.get("message") or text[0])[:600]}')
        # where in Cauldron's own code
        for line in [t for t in text if 'app.hearth.cauldron' in t or 'app.flint' in t][:4]:
            print('FIRETEST     ' + line.strip())
        # an error, not a check that said no: also where it broke, which is often not in Cauldron's code
        if 'AssertionError' not in text[0]:
            for line in [t for t in text if t.strip().startswith(('at ', 'Caused by'))][:12]:
                print('FIRETEST     broke ' + line.strip())
print(f'FIRETEST all: {total} run in {len(wanted)} classes, ' + ('everything passed' if not bad else f'{bad} NOT PASSED'))
summary = os.environ.get('GITHUB_STEP_SUMMARY')
if summary:
    with open(summary, 'a') as s:
        s.write(f'### Firelight tests\n\n{total} run in {len(wanted)} classes, ' + ('everything passed' if not bad else f'**{bad} not passed**') + '.\n\n')
sys.exit(1 if bad else 0)
