const applicationsUrl = '/api/applications';
const demoUserId = '10000000-0000-0000-0000-000000000001';
const applications = document.querySelector('#applications');
const offers = document.querySelector('#offers');
const refresh = document.querySelector('#refresh');
const feedback = document.querySelector('#feedback');
const confirmation = document.querySelector('#confirmation');
const dateFormat = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' });
const statuses = { SENT: 'Envoyée', ONGOING: 'En cours', ARCHIVED: 'Archivée' };
let applicationToDelete;
let busy = false;

function element(tag, text, className = '') {
  const node = document.createElement(tag);
  node.textContent = text;
  node.className = className;
  return node;
}

async function request(url, options) {
  const response = await fetch(url, options);
  if (!response.ok) throw new Error(`HTTP ${response.status}`);
  return response;
}

function renderApplication(application) {
  const { title } = application.offerSnapshot;
  const companyName = application.companyName ?? application.offerSnapshot.companyName;
  const card = element('li', '', 'card');
  const top = element('div', '', 'card-top');
  const badge = element('span', statuses[application.status] ?? application.status, 'badge');
  badge.classList.add(application.status);
  const remove = element('button', '🗑︎', 'icon');
  remove.type = 'button';
  remove.setAttribute('aria-label', `Supprimer la candidature : ${title} chez ${companyName}`);
  remove.addEventListener('click', () => {
    applicationToDelete = application;
    document.querySelector('#confirm-description').textContent = `${title} — ${companyName}`;
    confirmation.returnValue = '';
    confirmation.showModal();
  });
  top.append(badge, remove);
  const heading = element('h3', '');
  const details = element('a', title);
  details.href = `application.html?id=${encodeURIComponent(application.id)}`;
  heading.append(details);
  card.append(top, heading, element('p', companyName, 'meta'),
    element('p', `Envoyée le ${dateFormat.format(new Date(application.sentAt))}`, 'meta'));
  return card;
}

function renderOffer(offer) {
  const row = element('li', '', 'offer');
  const summary = element('div', '');
  summary.append(element('h3', offer.title),
    element('p', [offer.companyName, offer.location].filter(Boolean).join(' · '), 'meta'));
  const create = element('button', 'Créer une candidature');
  create.type = 'button';
  create.setAttribute('aria-label', `Créer une candidature : ${offer.title} chez ${offer.companyName}`);
  create.addEventListener('click', () => run(async () => {
    await request(applicationsUrl, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        userId: demoUserId,
        jobOfferSnapshotId: offer.snapshotId,
        sentAt: new Date().toISOString(),
      }),
    });
    report('Candidature créée.');
    await loadApplications();
  }, 'Création impossible'));
  row.append(summary, create);
  return row;
}

async function loadList(url, list, stateId, render, empty, unavailable) {
  const state = document.getElementById(stateId);
  try {
    const response = await request(url);
    const items = await response.json();
    list.replaceChildren(...items.map(render));
    state.textContent = items.length ? '' : empty;
    state.hidden = items.length > 0;
  } catch (error) {
    state.textContent = `${unavailable} (${error.message}).`;
    state.hidden = false;
  }
}

function loadApplications() {
  return loadList(applicationsUrl, applications, 'applications-state', renderApplication,
    'Aucune candidature.', 'Impossible d’actualiser les candidatures');
}

function loadOffers() {
  return loadList('/api/job-offers', offers, 'offers-state', renderOffer,
    'Aucune offre disponible.', 'Impossible d’actualiser les offres');
}

function report(message, isError = false) {
  feedback.textContent = message;
  feedback.classList.toggle('error', isError);
}

async function run(action, failureMessage) {
  if (busy) return;
  busy = true;
  report('');
  document.querySelectorAll('main button').forEach(button => { button.disabled = true; });
  try {
    await action();
  } catch (error) {
    report(`${failureMessage} (${error.message}).`, true);
  } finally {
    busy = false;
    document.querySelectorAll('main button').forEach(button => { button.disabled = false; });
  }
}

confirmation.addEventListener('close', () => {
  const application = applicationToDelete;
  applicationToDelete = undefined;
  if (confirmation.returnValue !== 'delete' || !application) return;

  run(async () => {
    await request(`${applicationsUrl}/${encodeURIComponent(application.id)}`, { method: 'DELETE' });
    report('Candidature supprimée.');
    await loadApplications();
  }, 'Suppression impossible');
});

function reload() {
  return run(() => Promise.all([loadApplications(), loadOffers()]), 'Actualisation impossible');
}

refresh.addEventListener('click', reload);
reload();
