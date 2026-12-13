'use strict';

const $ = selector => document.querySelector(selector);
const itemsPath = '/api/v1/lost-items';
const records = new Map();
const empty = $('#items .empty');
let token;
let expiresAt;

async function api(path, { method = 'GET', body, anonymous } = {}) {
    const headers = { 'X-Correlation-Id': crypto.randomUUID() };
    if (body) headers['Content-Type'] = 'application/json';
    if (token && !anonymous) headers.Authorization = 'Bearer ' + token;
    const response = await fetch(path, { method, headers, body: JSON.stringify(body) });
    const data = await response.json().catch(() => ({ message: 'Ответ сервера недоступен.' }));
    const visible = data.accessToken ? { tokenType: data.tokenType, expiresIn: data.expiresIn } : data;
    $('#api-result').textContent = method + ' ' + path + '\nHTTP ' + response.status + '\n' +
        JSON.stringify(visible, null, 2);
    return { response, data };
}

function message(text, target = '#feedback', details) {
    const box = document.createElement('p');
    box.className = details ? 'feedback error' : 'feedback';
    box.textContent = details?.correlationId ? text + ' · ID ' + details.correlationId : text;
    $(target).replaceChildren(box);
}

function showError({ response, data }, target) {
    message([response.status, data.code, data.message].filter(Boolean).join(' · '), target, data);
}

function render() {
    const list = $('#items');
    list.replaceChildren();
    if (!records.size) list.append(empty);
    for (const item of records.values()) {
        const card = $('#item-template').content.firstElementChild.cloneNode(true);
        card.querySelector('.item-key').textContent = item.businessKey;
        card.querySelector('h3').textContent = item.title;
        card.querySelector('.item-id').textContent = item.id;
        const badge = card.querySelector('.badge');
        badge.textContent = item.status;
        badge.classList.toggle('found', item.status === 'FOUND');
        card.querySelector('[data-read]').onclick = () => read(item.id);
        card.querySelector('[data-found]').onclick = () => update(itemPath(item.id) + '/found', { method: 'POST' });
        list.append(card);
    }
}

const itemPath = id => itemsPath + '/' + encodeURIComponent(id);
const read = (id, anonymous = false) => update(itemPath(id), { anonymous });

async function update(path, options) {
    try {
        const result = await api(path, options);
        if (!result.response.ok) return showError(result);
        const item = result.data;
        records.set(item.id, item);
        $('#item-id').value = item.id;
        render();
        message(result.response.status + ' · Статус: ' + item.status);
    } catch {
        message('Сервер недоступен.', '#feedback', {});
    }
}

$('#auth-form').onsubmit = async event => {
    event.preventDefault();
    const button = $('#auth-submit');
    button.disabled = true;
    try {
        const body = { username: $('#username').value, password: $('#password').value };
        $('#password').value = '';
        const login = await api('/api/v1/auth/login', { method: 'POST', body });
        if (!login.response.ok) return showError(login, '#auth-error');
        token = login.data.accessToken;
        expiresAt = Date.now() + login.data.expiresIn * 1000;
        const me = await api('/api/me');
        if (!me.response.ok) {
            token = undefined;
            return showError(me, '#auth-error');
        }
        $('#auth-card').classList.add('hidden');
        $('#session-card').classList.remove('hidden');
        $('#identity').textContent = me.data.username;
        $('#welcome').textContent = me.data.username;
        $('#roles').textContent = me.data.authorities.join(', ');
        $('#expires').textContent = 'Сессия: ' + login.data.expiresIn / 60 + ' мин.';
        $('#auth-error').replaceChildren();
        message('Вход выполнен.');
    } catch {
        token = undefined;
        message('Сервер недоступен.', '#auth-error', {});
    } finally {
        button.disabled = false;
    }
};

$('#logout').onclick = () => {
    token = undefined;
    expiresAt = 0;
    records.clear();
    render();
    $('#auth-card').classList.remove('hidden');
    $('#session-card').classList.add('hidden');
    $('#identity').textContent = 'Вы не вошли';
    $('#api-result').textContent = 'Вы вышли.';
    message('Следующий запрос без токена вернёт 401.');
};

$('#create-form').onsubmit = event => {
    event.preventDefault();
    const body = { businessKey: $('#business-key').value, title: $('#item-title').value };
    update(itemsPath, { method: 'POST', body });
};
$('#find-form').onsubmit = event => {
    event.preventDefault();
    read($('#item-id').value);
};
$('#anonymous').onclick = () => read($('#item-id').value || '00000000-0000-0000-0000-000000000000', true);
setInterval(() => { if (token && Date.now() >= expiresAt) $('#logout').click(); }, 1000);
fetch('/actuator/health').then(r => r.json()).then(health => {
    $('#health').textContent = health.status === 'UP' ? 'Сервис доступен' : 'Сервис требует внимания';
}).catch(() => { $('#health').textContent = 'Нет связи с сервером'; });
