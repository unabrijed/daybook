export const questions = [
  {
    id: 'about',
    title: 'What is Hardbound?',
    answer: 'Hardbound is an offline balance journal for Android. You enter a balance by hand and keep up to 30 recorded days of history for each log on your phone.'
  },
  {
    id: 'offline',
    title: 'Can I check my balance if my bank’s app is down?',
    answer: 'Yes, if you saved a balance before the outage. Open Hardbound on your phone to see the amount and date offline. Your balance may have changed since that entry. Check with your bank for the current amount.'
  },
  {
    id: 'bank-access',
    title: 'Does Hardbound need my bank login?',
    answer: 'No. The offline Android app has no internet permission and never asks for your banking password. The separate Hardbound Demo app offers optional test connections.'
  },
  {
    id: 'history',
    title: 'What happens if I skip a day or enter a balance twice?',
    answer: 'Skipped days stay blank. A new entry for the same bank log on the same UTC day replaces the previous one. Each log keeps the latest 30 days you actually recorded.'
  },
  {
    id: 'privacy',
    title: 'Where is my balance history stored?',
    answer: 'Hardbound encrypts your profile and balance history on your phone. There is no cloud backup. Uninstalling the app erases your entries, and losing the phone can mean losing the journal. This website uses no analytics or advertising cookies.',
    link: { path: '/privacy', label: 'Read the demo privacy notice' }
  },
  {
    id: 'demo',
    title: 'Can I try Hardbound in a browser?',
    answer: 'Yes. The browser demo shows 30 days of fictional balances for two accounts. It runs on a separate site and cannot read the journal on your phone.',
    link: { path: '/', label: 'Open the browser demo' }
  },
  {
    id: 'android',
    title: 'How can I get Hardbound for Android?',
    answer: 'Hardbound is in a private pilot for Android 11 or later. You need a pilot build and a phone with a screen lock. Use fictional details and balances during testing.'
  }
];
