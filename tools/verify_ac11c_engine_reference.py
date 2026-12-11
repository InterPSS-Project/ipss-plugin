#!/usr/bin/env python3
"""Compatibility entry point for the qualified AC11C command line.

Model selection stays fixed to AC11C here. Use the shared explicit-model tool
for AC9C. Existing arguments, original gates and no-install behavior are retained.
"""
from pathlib import Path
import runpy
import sys
if any(arg=='--model' or arg.startswith('--model=') for arg in sys.argv[1:]):
    raise SystemExit('Use verify_exciter_engine_reference.py for explicit model selection')
sys.argv.extend(['--model','AC11C'])
runpy.run_path(str(Path(__file__).with_name('verify_exciter_engine_reference.py')),run_name='__main__')
