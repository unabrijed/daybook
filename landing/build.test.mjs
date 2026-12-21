import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync, symlinkSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';

const here = fileURLToPath(new URL('.', import.meta.url));
function build(t, env = {}, failure = false) {
  const cwd = mkdtempSync(join(tmpdir(), 'hardbound-site-'));
  t.after(() => rmSync(cwd, { recursive: true, force: true }));
  symlinkSync(join(here, 'src'), join(cwd, 'src'), 'dir');
  const run = spawnSync(process.execPath, [join(here, 'build.mjs')], {
    cwd, env: { PATH: process.env.PATH, ...env }, encoding: 'utf8'
  });
  if (failure) {
    assert.equal(run.status, 1);
    return run.stderr;
  }
  assert.equal(run.status, 0, run.stderr);
  return (file, encoding = 'utf8') => readFileSync(join(cwd, 'dist', file), encoding);
}

test('public build keeps canonical URLs, social cards, answers and app identity together', t => {
  const site = 'https://journal.example';
  const demo = 'https://demo.example';
  const read = build(t, { SITE_ORIGIN: site, DEMO_ORIGIN: demo, VERCEL_ENV: 'production',
    VERCEL_PROJECT_PRODUCTION_URL: 'project.example' });
  const html = read('index.html');
  assert.doesNotMatch(html, /localhost|127\.0\.0\.1|project\.example|\{\{|Stilltally|DayBook|Good Copy|Notch|brand\/notch/);
  assert.ok(html.includes('<link rel="canonical" href="' + site + '/">'));
  assert.ok(html.includes('href="' + demo + '/"'));
  for (const tag of ['og:image', 'twitter:image']) {
    assert.ok(html.includes('"' + tag + '" content="' + site + '/brand/social.png"'));
  }
  assert.ok(read('robots.txt').includes('Sitemap: ' + site + '/sitemap.xml'));
  assert.ok(read('sitemap.xml').includes('<loc>' + site + '/</loc>'));
  const graph = JSON.parse(html.match(/<script type="application\/ld\+json">(.*?)<\/script>/s)[1])['@graph'];
  const find = type => graph.find(node => node['@type'] === type);
  assert.equal(find('WebSite').url, site + '/');
  const app = find('MobileApplication');
  assert.equal(app.name, 'Hardbound');
  assert.equal(app.headline, 'Built for blackouts.');
  assert.equal(app.softwareHelp['@id'], find('FAQPage')['@id']);
  assert.ok(html.includes('Built for <br><em>blackouts.</em>'));
  assert.ok(html.includes('src="brand/hardbound.svg"'));
  assert.match(read('brand/hardbound.svg'), /<path /);
  assert.match(read('llms.txt'), /^# Hardbound\n/);
  const manifest = JSON.parse(read('site.webmanifest'));
  assert.equal(manifest.short_name, app.name);
  assert.equal(manifest.name, 'Hardbound — Offline Balance Journal for Android');
  assert.equal(find('WebPage').name, manifest.name);
  assert.ok(html.includes('<title>' + manifest.name + '</title>'));
  for (const prefix of ['og', 'twitter']) {
    assert.ok(html.includes('"' + prefix + ':title" content="' + manifest.name + '"'));
    assert.ok(html.includes('"' + prefix + ':description" content="' + find('WebPage').description + '"'));
  }
  const card = read('brand/social.png', null);
  assert.deepEqual([card.readUInt32BE(16), card.readUInt32BE(20)], [1200, 630]);
  const ids = Array.from(html.matchAll(/ id="([^"]+)"/g), match => match[1]);
  assert.equal(new Set(ids).size, ids.length, 'HTML ids must be unique');
  const questions = find('FAQPage').mainEntity;
  assert.equal(questions.length, html.match(/<details /g).length);
  for (const q of questions) {
    assert.ok(ids.includes(new URL(q.url).hash.slice(1)));
    assert.ok(html.includes('<summary>' + q.name + '</summary>'));
    assert.ok(html.includes(q.acceptedAnswer.text));
    assert.ok(read('llms.txt').includes(q.acceptedAnswer.text));
  }
  for (const icon of manifest.icons) {
    const data = read(icon.src, null);
    assert.equal(data.readUInt32BE(16) + 'x' + data.readUInt32BE(20), icon.sizes);
  }
});

test('production falls back to the landing project domain', t => {
  const read = build(t, { VERCEL_ENV: 'production', VERCEL_PROJECT_PRODUCTION_URL: 'hardbound.example' });
  assert.match(read('robots.txt'), /Allow: \/\n/);
  assert.match(read('index.html'), /content="index,follow,max-image-preview:large"/);
  assert.match(read('sitemap.xml'), /https:\/\/hardbound\.example\//);
});

test('local and preview builds stay out of search', t => {
  for (const env of [{}, { VERCEL_ENV: 'preview', SITE_ORIGIN: 'https://journal.example' }]) {
    const read = build(t, env);
    assert.match(read('index.html'), /content="noindex,nofollow"/);
    assert.match(read('robots.txt'), /Disallow: \//);
  }
});

test('unsafe origins and mixed deployments fail the build', t => {
  for (const env of [
    { SITE_ORIGIN: 'https://demo.example', DEMO_ORIGIN: 'https://demo.example' },
    { SITE_ORIGIN: 'https://user:pass@site.example' },
    { DEMO_ORIGIN: 'http://demo.example' },
    { SITE_ORIGIN: 'https://site.example/callback' },
    { VERCEL_ENV: 'production' }
  ]) assert.match(build(t, env, true), /separate landing|bare HTTPS|Production requires/);
});
