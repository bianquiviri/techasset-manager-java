#!/usr/bin/env python3
import subprocess, re
from pathlib import Path
root=Path(__file__).resolve().parents[2]
for name in subprocess.check_output(['git','ls-files','-z','--','src'],cwd=root).decode().split('\0'):
 if not name.endswith('.java'): continue
 f=root/name
 if not f.is_file(): continue
 s=f.read_text(errors='replace')
 types=re.findall(r'(?m)^\s*(?:public\s+)?(?:final\s+|abstract\s+)?(?:class|interface|record|enum)\s+(\w+)',s)
 print(name+': '+', '.join(types))
