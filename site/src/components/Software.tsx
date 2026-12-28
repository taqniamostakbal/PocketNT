import React, {useState} from 'react';
import Link from '@docusaurus/Link';
import Layout from '@theme/Layout';
import type {Build, Program, Software as List} from '../../plugins/software';
import styles from './Software.module.css';

const github = 'https://github.com/everettjf/PocketNT';
const KINDS = {all: 'All', arm64: 'ARM64', x64: 'x64', x86: 'x86'} as const;
type Kind = keyof typeof KINDS;

/** The form for a program, with what is known already filled in. */
function report(program = '') {
  const q = new URLSearchParams({template: 'program.yml', title: `[Program] ${program}`});
  if (program) q.set('program', program);
  return `${github}/issues/new?${q}`;
}

function Tested({kind, build, name}: {kind: Exclude<Kind, 'all'>; build: Build; name: string}) {
  return (
    <div className={styles.build}>
      <p className={styles.head}>
        <span className={styles[kind]}>{KINDS[kind]}</span> {build.version}
        {build.limited && <span className={styles.limited}>with limits</span>}
      </p>
      <p><b>Get</b> {build.get}</p>
      {build.help && <p><Link to={`/docs/programs#${build.help}`}>How to install it</Link></p>}
      <p><b>Tried</b> {build.tried}</p>
      <Link to={report(`${name} ${build.version}, ${KINDS[kind]}`)} aria-label={`Report a problem with ${name} for ${KINDS[kind]}`}>Report a problem</Link>
    </div>
  );
}

export default function Software({software}: {software: List}) {
  const [text, setText] = useState('');
  const [kind, setKind] = useState<Kind>('all');
  const count = (k: Kind) => software.programs.filter((p) => k === 'all' || p[k]).length;
  const wanted = (name: string) => name.toLowerCase().includes(text.trim().toLowerCase());
  const reported = software.reported.filter((p) => wanted(p.name));
  const shown = software.programs.filter((p: Program) => (kind === 'all' || p[kind]) && wanted(p.name));
  return (
    <Layout title="Software that runs" description="Windows programs tested with PocketNT on Android, for ARM64, x64 and x86: what to download, what was tried, and what does not work.">
      <main className={styles.wrap}>
        <h1>Software that runs</h1>
        <p className={styles.lead}>
          Programs we tested on a Pixel 10 Pro, with {software.tested}. Is there a version for ARM64? Take that one: it runs
          natively and starts faster. x64 and 32-bit (x86) programs run through Prism, Windows' own translator.
        </p>
        <div className={styles.bar}>
          <input type="search" value={text} onChange={(e) => setText(e.target.value)} placeholder="Search for a program" aria-label="Search for a program" />
          <div role="group" aria-label="Processor">
            {(Object.keys(KINDS) as Kind[]).map((k) => (
              <button key={k} type="button" aria-pressed={kind === k} onClick={() => setKind(k)}>{KINDS[k]} <span>{count(k)}</span></button>
            ))}
          </div>
        </div>
        <p className={styles.none} role="status">
          {shown.length === 0 && (kind !== 'all' || reported.length === 0) && <>Not tested by us yet. Try it, and <Link to={report(text.trim())}>tell us how it goes</Link>.</>}
        </p>
        <ul className={styles.list}>
          {shown.map((p) => (
            <li key={p.name}>
              <h2><Link to={p.url}>{p.name}</Link></h2>
              {p.arm64 && (kind === 'all' || kind === 'arm64') && <Tested kind="arm64" build={p.arm64} name={p.name} />}
              {p.x64 && (kind === 'all' || kind === 'x64') && <Tested kind="x64" build={p.x64} name={p.name} />}
              {p.x86 && (kind === 'all' || kind === 'x86') && <Tested kind="x86" build={p.x86} name={p.name} />}
            </li>
          ))}
        </ul>
        {kind === 'all' && reported.length > 0 && (
          <section aria-labelledby="reported">
            <h2 id="reported" className={styles.reported}>Reported by users</h2>
            <p>We have not tried these ourselves: people who use PocketNT told us of them.</p>
            <ul className={styles.list}>
              {reported.map((p) => (
                <li key={p.name}>
                  <h2><Link to={p.url}>{p.name}</Link></h2>
                  <div className={styles.build}>
                    <p className={styles.head}>
                      {p.kind.toLowerCase() in KINDS && <span className={styles[p.kind.toLowerCase()]}>{p.kind}</span>}
                      {p.limited && <span className={styles.limited}>with limits</span>}
                    </p>
                    <p><b>Reported</b> {p.what}</p>
                    {p.issue && <Link to={p.issue}>Read the report</Link>}
                  </div>
                </li>
              ))}
            </ul>
          </section>
        )}
        <section className={styles.notes}>
          <h2>Something does not work, or is missing?</h2>
          <p>
            A test here is a beginning, and no promise that everything in a program works. If you find a problem,{' '}
            <Link to={report()}>open an issue</Link> and attach the log: in the app, <em>Help and feedback</em> → <em>Report a problem</em>.
            Tell us too of programs that work and are not listed.
          </p>
          <h2>What does not run</h2>
          <p>
            Apps from the Store, and programs that need OpenGL 3 or a driver of their own.{' '}
            <Link to="/docs/programs#what-to-know">How to install programs</Link>, <Link to="/docs/programs#do-not-work">what does not work, and why</Link>.
          </p>
        </section>
      </main>
    </Layout>
  );
}
