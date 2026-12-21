'use strict';

const select = selector => document.querySelector(selector);

// Each contour follows a slightly different pair of curves across the hero.
const waves = select('.waves g');
for (let i = 0; i < 45; i++) {
  const t = i / 44;
  const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
  path.setAttribute('d', `M-10 ${465 + 195*t}
    C${200 + 100*t} ${620 + 85*t} ${364 + 130*t} ${740 - 220*t} 745 ${518 + 115*t}
    S1180 ${70 + 560*t} 1450 ${202 + 160*t}`);
  waves.append(path);
}

// Fictional GBP entries in pence, matching the dashboard’s everyday account.
const historyGBP = [
  404820, 413700, 412500, 421250, 414820, 424450, 431510, 429000, 434500, 419220,
  416400, 422250, 419900, 429100, 443500, 442900, 452300, 441660, 439420, 446160,
  448200, 441990, 459210, 468940, 466200, 478420, 473900, 479430, 475010, 486240
];
const ranges = document.querySelectorAll('[data-days]');
function draw(days) {
  const values = historyGBP.slice(-days);
  const low = Math.min(...values);
  const high = Math.max(...values);
  const points = values.map((v, i) => [
    4 + 256 * i / (days - 1),
    93 - 84 * (v - low) / (high - low || 1)
  ]);
  const line = 'M' + points.join(' L');
  select('#line').setAttribute('d', line);
  select('#area').setAttribute('d', line + ' V107 H4 Z');
  select('#end').setAttribute('cx', points.at(-1)[0]);
  select('#end').setAttribute('cy', points.at(-1)[1]);
  const change = (values.at(-1) - values[0]) / 100;
  select('#change').textContent = (change >= 0 ? '↗ £' : '↘ £') + Math.abs(change).toFixed(2);
  select('#period').textContent = 'in ' + days + ' days';
  for (const button of ranges) {
    button.setAttribute('aria-pressed', Number(button.dataset.days) === days);
  }
}
for (const button of ranges) {
  button.addEventListener('click', () => draw(Number(button.dataset.days)));
}
draw(30);

const eye = select('#visibility');
eye.addEventListener('click', () => {
  const hidden = select('.screen').classList.toggle('masked');
  eye.setAttribute('aria-label', hidden ? 'Show balances' : 'Hide balances');
  for (const value of document.querySelectorAll('.value')) {
    value.setAttribute('aria-hidden', hidden);
  }
});

const dialog = select('dialog');
for (const button of document.querySelectorAll('[data-pilot]')) {
  button.addEventListener('click', () => dialog.showModal());
}
const toggle = select('.toggle');
const menu = select('#menu');
function setMenu(open) {
  toggle.setAttribute('aria-expanded', open);
  menu.classList.toggle('open', open);
}
function revealAnswer() {
  const target = document.getElementById(location.hash.slice(1));
  if (target instanceof HTMLDetailsElement) target.open = true;
}
revealAnswer();
window.addEventListener('hashchange', revealAnswer);
select('[href="#privacy"]').addEventListener('click', () => {
  select('#privacy').open = true;
});
document.addEventListener('click', event => {
  setMenu(toggle.contains(event.target) && !menu.classList.contains('open'));
});
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && menu.classList.contains('open')) {
    setMenu(false);
    toggle.focus();
  }
});
