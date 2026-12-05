const id = new URLSearchParams(location.search).get('id');
const url = `/api/applications/${encodeURIComponent(id)}`;
const detail = document.querySelector('#application-detail');
const pageFeedback = document.querySelector('#page-feedback');
const stepFeedback = document.querySelector('#step-feedback');
const stepsList = document.querySelector('#steps');
const stepEditor = document.querySelector('#step-editor');
const stepForm = document.querySelector('#step-form');
const stepConfirmation = document.querySelector('#step-confirmation');
const controls = stepForm.elements;
const dateFormat = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
const statuses = { SENT: 'Envoyée', ONGOING: 'En cours', ARCHIVED: 'Archivée' };
const results = {
  '': 'Non renseigné', SUCCEEDED: 'Réussie', REJECTED: 'Refusée',
  WITHDRAWN: 'Retirée', NO_RESPONSE: 'Sans réponse',
};
const stepTypes = {
  SCREENING: 'Présélection', INTERVIEW: 'Entretien', TECHNICAL_TEST: 'Test technique',
  TAKE_HOME_ASSIGNMENT: 'Exercice à domicile', LIVE_CODING: 'Coding en direct',
  FINAL_INTERVIEW: 'Entretien final', OTHER: 'Autre',
};
const stepFormats = {
  '': 'Non renseigné', ON_SITE: 'Sur place', VIDEO_CALL: 'Visioconférence', PHONE_CALL: 'Téléphone',
  TAKE_HOME: 'À domicile', LIVE: 'En direct', ASYNCHRONOUS: 'Asynchrone', OTHER: 'Autre',
};
const stepStatuses = {
  TO_SCHEDULE: 'À planifier', SCHEDULED: 'Planifiée', COMPLETED: 'Terminée', CANCELLED: 'Annulée',
};
const stepTextFields = {
  objective: 'Objectif', practicalInformation: 'Informations pratiques',
  preparationNotes: 'Notes de préparation', debrief: 'Débrief',
};
let application;
let steps = [];
let editingStep;
let deletingStep;
let busy = false;

function node(tag, value, className = '') {
  const item = document.createElement(tag);
  item.textContent = value;
  item.className = className;
  return item;
}

function renderFacts(list, entries) {
  list.replaceChildren(...entries.map(([label, value]) => {
    const group = document.createElement('div');
    group.append(node('dt', label), node('dd', value || '—'));
    return group;
  }));
}

function fillOptions(select, labels) {
  for (const [value, label] of Object.entries(labels)) {
    const option = node('option', label);
    option.value = value;
    select.append(option);
  }
}

function toDate(value) {
  // A ZonedDateTime can include a region suffix in addition to its UTC offset.
  return new Date(value.replace(/\[.*\]$/, ''));
}

function displayDate(value) {
  return value ? dateFormat.format(toDate(value)) : null;
}

function localDateInput(value) {
  if (!value) return '';
  const date = toDate(value);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

async function request(path, method = 'GET', body) {
  const options = { method };
  if (body !== undefined) {
    options.headers = { 'Content-Type': 'application/json' };
    options.body = JSON.stringify(body);
  }
  const response = await fetch(path, options);
  if (!response.ok) {
    const error = await response.json().catch(() => null);
    throw new Error(error?.message || `HTTP ${response.status}`);
  }
  return response.status === 204 ? undefined : response.json();
}

async function run(action, feedback = pageFeedback, form) {
  if (busy) return;
  busy = true;
  feedback.textContent = '';
  feedback.classList.remove('error');
  const buttons = form ? [...form.querySelectorAll('button')] : [];
  buttons.forEach(button => { button.disabled = true; });
  try {
    await action();
  } catch (error) {
    feedback.textContent = error.message;
    feedback.classList.add('error');
  } finally {
    busy = false;
    buttons.forEach(button => { button.disabled = false; });
  }
}

function renderApplication() {
  const snapshot = application.offerSnapshot;
  document.querySelector('#application-title').textContent = snapshot.title;
  document.querySelector('#company').textContent = application.companyName ?? snapshot.companyName;
  renderFacts(document.querySelector('#application-fields'), [
    ['Date d’envoi', displayDate(application.sentAt)], ['Canal', application.channel],
    ['Identifiant de candidature', application.id], ['Identifiant utilisateur', application.userId],
  ]);
  renderFacts(document.querySelector('#snapshot-fields'), [
    ['Lieu', snapshot.location], ['Pays', snapshot.country],
    ['Organisation du travail', snapshot.workArrangement], ['Version capturée le', displayDate(snapshot.capturedAt)],
    ['Identifiant de l’offre', snapshot.jobOfferId], ['Identifiant du snapshot', snapshot.id],
  ]);
  document.querySelector('#offer-content').textContent = snapshot.content;
}

function setupTrackingForm(field, labels) {
  const form = document.querySelector(`#${field}-form`);
  const select = form.elements.namedItem(field);
  fillOptions(select, labels);
  form.addEventListener('submit', event => {
    event.preventDefault();
    const value = select.value || null;
    if (value === application[field]) return;
    run(async () => {
      application = await request(`${url}/${field}`, 'PATCH', { [field]: value });
      select.value = application[field] ?? '';
      pageFeedback.textContent = field === 'status' ? 'Statut enregistré.' : 'Résultat enregistré.';
    }, pageFeedback, form);
  });
  return select;
}

function renderSteps() {
  const ordered = [...steps].sort((a, b) => {
    const aTime = a.scheduledAt ? toDate(a.scheduledAt).getTime() : Infinity;
    const bTime = b.scheduledAt ? toDate(b.scheduledAt).getTime() : Infinity;
    return aTime - bTime || a.id.localeCompare(b.id);
  });
  stepsList.replaceChildren(...ordered.map(renderStep));
  document.querySelector('#steps-empty').hidden = steps.length > 0;
}

function renderStep(step) {
  const row = node('li', '', 'panel');
  const heading = node('div', '', 'section-heading');
  heading.append(node('h3', step.title), node('span', stepStatuses[step.status], 'badge'));
  const facts = node('dl', '', 'facts');
  renderFacts(facts, [
    ['Type', stepTypes[step.type]], ['Format', stepFormats[step.format]],
    ['Date et heure', displayDate(step.scheduledAt)], ['Participants', step.participants.join('\n')],
    ...Object.entries(stepTextFields).map(([field, label]) => [label, step[field]]),
  ]);
  const actions = node('div', '', 'form-actions');
  const edit = node('button', 'Modifier', 'secondary');
  edit.setAttribute('aria-label', `Modifier l’étape : ${step.title}`);
  edit.addEventListener('click', () => openStepEditor(step));
  const remove = node('button', '🗑︎', 'icon');
  remove.setAttribute('aria-label', `Supprimer l’étape : ${step.title}`);
  remove.addEventListener('click', () => {
    if (busy) return;
    deletingStep = step;
    document.querySelector('#step-confirm-description').textContent = step.title;
    stepConfirmation.returnValue = '';
    stepConfirmation.showModal();
  });
  actions.append(edit, remove);
  row.append(heading, facts, actions);
  return row;
}

function openStepEditor(step) {
  if (busy) return;
  editingStep = step;
  stepForm.reset();
  document.querySelector('#editor-title').textContent = step ? 'Modifier l’étape' : 'Ajouter une étape';
  controls.namedItem('title').value = step?.title ?? '';
  controls.namedItem('type').value = step?.type ?? 'INTERVIEW';
  controls.namedItem('status').value = step?.status ?? 'TO_SCHEDULE';
  controls.namedItem('format').value = step?.format ?? '';
  controls.namedItem('scheduledAt').value = localDateInput(step?.scheduledAt);
  controls.namedItem('participants').value = step?.participants.join('\n') ?? '';
  for (const field of Object.keys(stepTextFields)) {
    controls.namedItem(field).value = step?.[field] ?? '';
  }
  updateDateRequirement();
  stepFeedback.textContent = '';
  stepEditor.showModal();
}

function updateDateRequirement() {
  controls.namedItem('scheduledAt').required = controls.namedItem('status').value === 'SCHEDULED';
}

function readStep() {
  const data = new FormData(stepForm);
  const title = data.get('title').trim();
  if (!title) throw new Error('Renseigne un titre pour cette étape.');
  const date = data.get('scheduledAt');
  const previousDate = editingStep?.scheduledAt ?? null;
  let scheduledAt = previousDate;
  if (date !== localDateInput(previousDate)) {
    scheduledAt = date ? new Date(date).toISOString() : null;
  }
  return {
    title,
    type: data.get('type'),
    status: data.get('status'),
    format: data.get('format') || null,
    scheduledAt,
    participants: data.get('participants').split('\n').map(name => name.trim()).filter(Boolean),
    ...Object.fromEntries(Object.keys(stepTextFields).map(field => [field, data.get(field).trim() || null])),
  };
}

controls.namedItem('status').addEventListener('change', updateDateRequirement);
fillOptions(controls.namedItem('type'), stepTypes);
fillOptions(controls.namedItem('format'), stepFormats);
fillOptions(controls.namedItem('status'), stepStatuses);
document.querySelector('#add-step').addEventListener('click', () => openStepEditor());
document.querySelector('#cancel-step').addEventListener('click', () => stepEditor.close());
stepEditor.addEventListener('cancel', event => { if (busy) event.preventDefault(); });

stepForm.addEventListener('submit', event => {
  event.preventDefault();
  run(async () => {
    const input = readStep();
    const isEdit = Boolean(editingStep);
    const path = isEdit ? `${url}/steps/${encodeURIComponent(editingStep.id)}` : `${url}/steps`;
    const saved = await request(path, isEdit ? 'PUT' : 'POST', input);
    steps = isEdit ? steps.map(step => step.id === saved.id ? saved : step) : [...steps, saved];
    stepEditor.close();
    renderSteps();
    pageFeedback.textContent = isEdit ? 'Étape modifiée.' : 'Étape ajoutée.';
    pageFeedback.classList.remove('error');
  }, stepFeedback, stepForm);
});

stepConfirmation.addEventListener('close', () => {
  const step = deletingStep;
  deletingStep = undefined;
  if (!step || stepConfirmation.returnValue !== 'delete') return;
  run(async () => {
    await request(`${url}/steps/${encodeURIComponent(step.id)}`, 'DELETE');
    steps = steps.filter(item => item.id !== step.id);
    renderSteps();
    pageFeedback.textContent = 'Étape supprimée.';
  });
});

const statusSelect = setupTrackingForm('status', statuses);
const resultSelect = setupTrackingForm('result', results);

async function load() {
  try {
    if (!id) throw new Error('Aucune candidature sélectionnée.');
    ({ application, steps } = await request(url));
    renderApplication();
    renderSteps();
    statusSelect.value = application.status;
    resultSelect.value = application.result ?? '';
    detail.hidden = false;
    pageFeedback.textContent = '';
  } catch (error) {
    pageFeedback.textContent = `Impossible d’ouvrir la candidature (${error.message}).`;
    pageFeedback.classList.add('error');
  }
}

load();
