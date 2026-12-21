import { copyFile, mkdir, readFile, writeFile } from 'node:fs/promises';
import { questions } from './questions.mjs';

function origin(value, name) {
  const url = new URL(value);
  const local = ['localhost', '127.0.0.1'].includes(url.hostname);
  if (url.href !== url.origin + '/' || !/^[a-z0-9.-]+$/.test(url.hostname) ||
      (url.protocol !== 'https:' && !(local && url.protocol === 'http:'))) {
    throw new Error(name + ' must be a bare HTTPS origin or a local development origin');
  }
  return url.origin;
}

const { SITE_ORIGIN, DEMO_ORIGIN, VERCEL_PROJECT_PRODUCTION_URL, VERCEL_ENV } = process.env;
const productionHost = VERCEL_PROJECT_PRODUCTION_URL && 'https://' + VERCEL_PROJECT_PRODUCTION_URL;
const site = origin(SITE_ORIGIN || productionHost || 'http://127.0.0.1:4173', 'SITE_ORIGIN');
const demo = origin(DEMO_ORIGIN || 'https://daybook-lake-zeta.vercel.app', 'DEMO_ORIGIN');
if (new URL(site).host === new URL(demo).host) throw new Error('Use separate landing and demo hosts');
const isLocal = url => ['127.0.0.1', 'localhost'].includes(new URL(url).hostname);
const indexable = !isLocal(site) && (!VERCEL_ENV || VERCEL_ENV === 'production');
if ((VERCEL_ENV === 'production' && isLocal(site)) || (indexable && isLocal(demo))) {
  throw new Error('Production requires a public SITE_ORIGIN and DEMO_ORIGIN');
}

const name = 'Hardbound';
const title = 'Hardbound — Offline Balance Journal for Android';
const description = 'Keep a private record of your bank balance on Android. Hardbound encrypts up to 30 recorded days on your phone so you can check your last entry offline.';
const home = site + '/';
const social = home + 'brand/social.png';
const schema = {
  '@context': 'https://schema.org',
  '@graph': [
    {
      '@type': 'WebSite', '@id': home + '#website', url: home,
      name, description, inLanguage: 'en-GB'
    },
    {
      '@type': 'WebPage', '@id': home + '#page', url: home, name: title,
      description, inLanguage: 'en-GB', isPartOf: { '@id': home + '#website' },
      mainEntity: { '@id': home + '#app' }, image: social,
      hasPart: { '@id': home + '#faq' }
    },
    {
      '@type': 'MobileApplication', '@id': home + '#app', name, url: home,
      description: questions[0].answer, applicationCategory: 'FinanceApplication',
      operatingSystem: 'Android 11 or later', softwareRequirements: 'Device screen lock',
      image: home + 'brand/icon-512.png', headline: 'Built for blackouts.',
      softwareHelp: { '@id': home + '#faq' },
      featureList: ['Manual balance entry', 'Offline history for 30 recorded days', 'On-device encryption']
    },
    {
      '@type': 'FAQPage', '@id': home + '#faq', url: home + '#faq', name: 'Hardbound questions',
      mainEntity: questions.map(({ id, title, answer }) => ({
        '@type': 'Question', url: home + '#' + id, name: title,
        acceptedAnswer: { '@type': 'Answer', text: answer }
      }))
    }
  ]
};

const faq = questions.map(({ id, title, answer, link }) => {
  const extra = link ? ` <a href="${demo}${link.path}">${link.label}</a>.`
    : id === 'android' ? ' <button data-pilot aria-haspopup="dialog">Open the setup guide</button>.' : '';
  return `<details id="${id}">
          <summary>${title}</summary>
          <p>${answer}${extra}</p>
        </details>`;
}).join('\n        ');

const tokens = {
  home, title, description, social, demo, faq,
  schema: JSON.stringify(schema).replaceAll('<', '\\u003c'),
  robots: indexable ? 'index,follow,max-image-preview:large' : 'noindex,nofollow'
};
const html = (await readFile('src/index.html', 'utf8')).replace(/\{\{(\w+)\}\}/g, (_, key) => {
  if (!Object.hasOwn(tokens, key)) throw new Error('Unknown template token ' + key);
  return tokens[key];
});

await mkdir('dist/brand', { recursive: true });
const files = ['style.css', 'preview.js', 'mark.svg', 'site.webmanifest',
  'brand/apple-touch-icon.png', 'brand/favicon-48.png', 'brand/icon-192.png',
  'brand/icon-512.png', 'brand/hardbound.svg', 'brand/social.png'];
for (const file of files) await copyFile('src/' + file, 'dist/' + file);

await writeFile('dist/index.html', html);
await writeFile('dist/robots.txt', indexable
  ? `User-agent: *\nAllow: /\n\nSitemap: ${home}sitemap.xml\n`
  : 'User-agent: *\nDisallow: /\n');
await writeFile('dist/sitemap.xml', `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url><loc>${home}</loc></url>
</urlset>
`);
await writeFile('dist/llms.txt', [
  '# Hardbound', '> ' + questions[0].answer, '## Android pilot',
  questions.slice(1).map(q => `- [${q.title}](${home}#${q.id}): ${q.answer}`).join('\n')
].join('\n\n') + '\n');
