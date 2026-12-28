import fs from 'node:fs';
import path from 'node:path';
import type {LoadContext, Plugin} from '@docusaurus/types';

/** One way to run a program: as ARM64 code, or as x64 or x86 code with Prism. */
export type Build = {version: string; get: string; tried: string; limited: boolean; help?: string};
export type Program = {name: string; url: string; arm64?: Build; x64?: Build; x86?: Build};
/** A program that somebody else told us of. */
export type Reported = {name: string; url: string; kind: string; what: string; limited: boolean; issue?: string};
export type Software = {tested: string; programs: Program[]; reported: Reported[]};

// What points to a section of the document is a link of its own on the page.
const plain = (s: string) => s.replace(/ See \[below\]\([^)]*\)\./g, '').replace(/, as for \[[^\]]*\]\([^)]*\)/g, '').replace(/\[([^\]]*)\]\([^)]*\)/g, '$1').replace(/[*`]/g, '').trim();

/** The rows of the table below a heading, each with its cells. */
function rows(text: string, heading: string): string[][] {
  const start = text.indexOf(`\n## ${heading}\n`);
  if (start < 0) throw new Error(`docs/programs.md has no "## ${heading}"`);
  const end = text.indexOf('\n## ', start + 4);
  const lines = text.slice(start, end < 0 ? undefined : end).split('\n').filter((l) => l.startsWith('|'));
  if (lines.length < 3) throw new Error(`"## ${heading}" in docs/programs.md has no table`);
  return lines.slice(2).map((l) => l.split('|').slice(1, -1).map((c) => c.trim()));
}

/** The page "Software" shows the tables of docs/programs.md, so that there is one list to keep. */
export default function software(context: LoadContext): Plugin {
  const file = path.resolve(context.siteDir, '../docs/programs.md');
  return {
    name: 'software',
    getPathsToWatch: () => [file],
    async loadContent() {
      const text = fs.readFileSync(file, 'utf8');
      const all = new Map<string, Program>();
      const add = (cell: string, version: string, get: string, tried: string, kind: 'arm64' | 'x64' | 'x86') => {
        const m = cell.match(/^\[([^\]]+)\]\(([^)]+)\)\s*(.*)$/);
        if (!m) throw new Error(`docs/programs.md: "${cell}" has no link to the program`);
        const p = all.get(m[1]) ?? {name: m[1], url: m[2]};
        all.set(m[1], p);
        if (p[kind]) p[kind]!.tried += `; ${plain(tried)}`;
        else p[kind] = {version: version || m[3], get: plain(get), tried: plain(tried), limited: /\*\*(but|No|stays)/.test(get + tried), help: (get + tried).match(/\(#([\w-]+)\)/)?.[1]};
      };
      for (const [name, version, get] of rows(text, 'With windows')) add(name, version, get, 'its window opens', 'arm64');
      for (const [name, get, tried] of rows(text, 'For the console')) add(name, '', get, tried, 'arm64');
      for (const [name, get, tried] of rows(text, 'For x64')) add(name, '', get, tried, 'x64');
      for (const [name, get, tried] of rows(text, 'For x86 (32-bit)')) add(name, '', get, tried, 'x86');
      const tested = text.match(/Last tested with (PocketNT [\d.]+ and Windows 11 \w+)/)?.[1];
      if (!tested) throw new Error('docs/programs.md does not say what it was tested with');
      const reported = rows(text, 'Reported by users').map(([name, kind, what]): Reported => {
        const m = name.match(/^\[([^\]]+)\]\(([^)]+)\)$/);
        if (!m) throw new Error(`docs/programs.md: "${name}" has no link to the program`);
        return {name: m[1], url: m[2], kind, what: plain(what.replace(/ \(\[#\d+\]\([^)]*\)\)/g, '')), limited: what.includes('**'), issue: what.match(/\((https:[^)]*\/issues\/\d+)\)/)?.[1]};
      });
      const found: Software = {tested, reported, programs: [...all.values()].sort((a, b) => a.name.localeCompare(b.name, 'en', {sensitivity: 'base'}))};
      return found;
    },
    async contentLoaded({content, actions}) {
      const data = await actions.createData('software.json', JSON.stringify(content as Software));
      actions.addRoute({path: '/software', component: '@site/src/components/Software.tsx', modules: {software: data}, exact: true});
    },
  };
}
