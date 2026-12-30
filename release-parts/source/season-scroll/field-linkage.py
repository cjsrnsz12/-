"""Check app-owned field references in an apktool-disassembled APK.

Run on all smali* folders, not maintenance Java compile-only stubs.
An external superclass can legitimately declare a referenced platform field;
such inherited references are left to Android's verifier.
"""
from pathlib import Path
import re
import sys


def check(root):
    classes = {}
    sources = []
    for path in Path(root).rglob('*.smali'):
        text = path.read_text()
        name = next(line.split()[-1] for line in text.splitlines() if line.startswith('.class '))
        parent = re.search(r'^\.super (\S+)', text, re.M)
        fields = {}
        for line in text.splitlines():
            if not line.startswith('.field '):
                continue
            declaration = line.split(' = ', 1)[0].split()
            fields[declaration[-1]] = 'static' in declaration[1:-1]
        if name in classes:
            raise ValueError('Duplicate class: ' + name)
        classes[name] = (fields, parent[1] if parent else None)
        sources.append((path, text))

    def resolve(owner, field, seen=None):
        seen = set() if seen is None else seen
        if owner in seen:
            raise ValueError('Cyclic superclass: ' + owner)
        seen.add(owner)
        if owner not in classes:
            return None if owner != 'Ljava/lang/Object;' else 'missing'
        fields, parent = classes[owner]
        if field in fields:
            return fields[field]
        return resolve(parent, field, seen) if parent else 'missing'

    issues = set()
    count = 0
    for path, text in sources:
        for op, owner, field in re.findall(
                r'\b([is](?:get|put)(?:-[\w]+)?) [^\n]*?, (Lkr/abyss/helper/[^;]+;)->([^\s]+)', text):
            count += 1
            if owner not in classes:
                issues.add(f'{path.name}: missing class {owner}')
                continue
            value = resolve(owner, field)
            if value == 'missing':
                issues.add(f'{path.name}: missing field {owner}->{field}')
            elif value is not None and value != op.startswith('s'):
                issues.add(f'{path.name}: wrong static/instance access {owner}->{field}')
    return len(classes), count, sorted(issues)


if __name__ == '__main__':
    classes, refs, issues = check(sys.argv[1])
    for issue in issues:
        print(issue)
    print(f'{classes} classes / {refs} app field accesses / {len(issues)} failures')
    sys.exit(bool(issues))
