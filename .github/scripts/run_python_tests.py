#!/usr/bin/env python3
"""Run ordinary unittest discovery with bounded, escaped CI failure annotations.

No extra imports/dependencies/network. Exit status remains failing if a test fails.
No environment or credential dumps. Full standard test output is still written.
"""
import argparse
import sys
import unittest


def escape(text):
    return text.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')


def run(directory, pattern='test*.py'):
    suite = unittest.TestLoader().discover(directory, pattern=pattern)
    result = unittest.TextTestRunner(verbosity=2).run(suite)
    for test, traceback in (result.failures + result.errors)[:10]:
        # Huge assertIn file dumps should not displace the actual exception/line.
        compact = '\n'.join(line[:1000] for line in traceback.splitlines())
        text = (str(test) + '\n' + compact)[:12000]
        for start in range(0, len(text), 3000):
            print('::error::Python tests: ' + escape(text[start:start+3000]), flush=True)
    return 0 if result.wasSuccessful() else 1


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('directory')
    parser.add_argument('--pattern', default='test*.py')
    arguments = parser.parse_args()
    raise SystemExit(run(arguments.directory, arguments.pattern))
