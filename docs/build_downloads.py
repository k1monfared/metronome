#!/usr/bin/env python3
"""Fill the watch download list and the counts in docs/index.html from docs/models.json.

Run from the repo root: python3 docs/build_downloads.py
The page has two places that are rewritten:
  <!-- downloads:start --> ... <!-- downloads:end -->   the folds with every watch file
  <!-- files -->N<!-- /files -->, <!-- series -->N<!-- /series -->   the counts in the text
"""
import html, json, os, re

HERE = os.path.dirname(os.path.abspath(__file__))
RELEASE = 'https://github.com/k1monfared/metronome/releases/download/metronome-v1/'
START, END = '<!-- downloads:start -->', '<!-- downloads:end -->'
TESTED = {'real watch': 'touch controls tested on a real watch'}


def link(f):
    href = ('downloads/' if f['host'] == 'repo' else RELEASE) + f['file']
    notes = [n for n in (TESTED.get(f['tested']), 'button controls' if f['version'] == 'buttons' else None) if n]
    tail = ' <span class="k1-muted">%d KB%s</span>' % (f['kb'], ''.join(', ' + n for n in notes))
    return '<li><a href="%s" download>%s</a>%s</li>' % (href, html.escape(f['label']), tail)


def render(data):
    out = ['<div>']
    for s in data:
        count = sum(len(m['files']) for m in s['models'])
        out.append('<details class="k1-fold"><summary>%s <span class="k1-muted">%d</span></summary>' % (html.escape(s['series']), count))
        for m in s['models']:
            out.append('<details class="k1-fold"><summary>%s</summary><ul class="k1-files">' % html.escape(m['name']))
            out.extend(link(f) for f in m['files'])
            out.append('</ul></details>')
        out.append('</details>')
    out.append('</div>')
    return '\n'.join(out)


def counts(data):
    files = sum(len(m['files']) for s in data for m in s['models'])
    return {'files': files, 'series': len([s for s in data if s['series'] != 'Special editions'])}


def main():
    data = json.load(open(os.path.join(HERE, 'models.json'), encoding='utf-8'))
    p = os.path.join(HERE, 'index.html')
    s = open(p, encoding='utf-8').read()
    a, b = s.index(START) + len(START), s.index(END)
    s = s[:a] + '\n' + render(data) + '\n' + s[b:]
    for name, n in counts(data).items():
        s = re.sub(r'<!-- %s -->.*?<!-- /%s -->' % (name, name), '<!-- %s -->%d<!-- /%s -->' % (name, n, name), s)
    open(p, 'w', encoding='utf-8').write(s)


if __name__ == '__main__':
    main()
