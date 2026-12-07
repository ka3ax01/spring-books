'use strict';
const button = document.querySelector('#sign');
const statusLine = document.querySelector('#status');
const token = document.querySelector('#token');
const result = document.querySelector('#result');

async function post(url, body) {
    const response = await fetch(url, {
        method: 'POST', credentials: 'same-origin', cache: 'no-store',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify(body),
    });
    if (response.status === 401) throw new Error('Сервер не подтвердил ЭЦП. Проверь сертификат и начни вход заново.');
    if (response.status === 429) throw new Error('Слишком много запросов. Попробуй позже.');
    if (response.status === 503) throw new Error('Сервис проверки ЭЦП сейчас недоступен.');
    if (!response.ok) throw new Error('Ошибка API (' + response.status + '). Проверь запуск профиля eds.');
    return response.json();
}

function signInNcaLayer(payload, expiresAt) {
    return new Promise((resolve, reject) => {
        const socket = new WebSocket('wss://127.0.0.1:13579');
        let sent = false;
        let finished = false;
        const remainingMs = Math.max(0, Date.parse(expiresAt) - Date.now());
        const timer = setTimeout(() => finish(new Error('Время ожидания NCALayer истекло.')), remainingMs);
        function finish(error, signature) {
            if (finished) return;
            finished = true;
            clearTimeout(timer);
            socket.close();
            if (error) reject(error);
            else resolve(signature);
        }
        socket.onerror = () => finish(new Error('Не удалось подключиться к NCALayer. Проверь, что он запущен.'));
        socket.onclose = () => finish(new Error('NCALayer закрыл соединение.'));
        socket.onmessage = event => {
            try {
                if (typeof event.data === 'string' && /^\s*$/.test(event.data)) return;
                const message = JSON.parse(event.data);
                if (!sent) {
                    if (!message.result?.version) return;
                    sent = true;
                    socket.send(JSON.stringify({
                        module: 'kz.gov.pki.knca.basics',
                        method: 'sign',
                        args: {
                            allowedStorages: ['PKCS12'],
                            format: 'cms',
                            data: payload,
                            signingParams: {decode: true, encapsulate: false, digested: false},
                            // Allow local test certificates in the picker; the server still
                            // enforces its pinned trust chain, person EKU and revocation.
                            signerParams: {extKeyUsageOids: ['1.2.398.3.3.4.1.1'], chain: []},
                            locale: 'ru',
                        },
                    }));
                    return;
                }
                if (message.status !== true) {
                    finish(new Error('NCALayer не сформировал подпись.'));
                    return;
                }
                let signature = message.body?.result;
                if (Array.isArray(signature) && signature.length === 1) [signature] = signature;
                if (typeof signature !== 'string' || !signature) {
                    finish(new Error('Подписание отменено или NCALayer не вернул одну подпись.'));
                    return;
                }
                signature = signature.replace(/-----BEGIN (CMS|PKCS7)-----|-----END (CMS|PKCS7)-----|\s/g, '');
                finish(null, signature);
            } catch {
                finish(new Error('Неожиданный ответ NCALayer.'));
            }
        };
    });
}

button.addEventListener('click', async () => {
    button.disabled = true;
    token.value = '';
    result.hidden = true;
    statusLine.textContent = 'Ожидаю подпись в NCALayer…';
    try {
        const challenge = await post('/api/auth/eds/challenge', {});
        const cmsBase64 = await signInNcaLayer(challenge.payloadBase64, challenge.expiresAt);
        const data = await post('/api/auth/eds/verify', {challengeId: challenge.id, cmsBase64});
        token.value = data.accessToken;
        result.hidden = false;
        statusLine.textContent = 'Вход подтверждён. Вставь токен в Swagger → Authorize.';
    } catch (error) {
        statusLine.textContent = error.message;
    } finally {
        button.disabled = false;
    }
});
