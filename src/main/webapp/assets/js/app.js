/**
 * CyberSeva Client-Side JavaScript (CSP-compliant: zero inline handlers).
 * Uses safe DOM creation (textContent) rather than innerHTML to prevent DOM XSS.
 */
(function () {
    'use strict';

    function clearElement(el) {
        while (el.firstChild) {
            el.removeChild(el.firstChild);
        }
    }

    function createDocInputCard(doc) {
        const card = document.createElement('div');
        card.className = 'cs-doc-item' + (doc.mandatory ? ' mandatory' : '');

        const header = document.createElement('div');
        header.className = 'd-flex justify-content-between align-items-center mb-2 flex-wrap gap-2';

        const label = document.createElement('label');
        label.className = 'form-label fw-semibold mb-0';
        label.setAttribute('for', 'doc_' + doc.id);
        label.textContent = doc.documentName;

        const badge = document.createElement('span');
        badge.className = doc.mandatory ? 'badge bg-danger' : 'badge bg-secondary';
        badge.textContent = doc.mandatory ? 'Mandatory' : 'Optional';

        header.appendChild(label);
        header.appendChild(badge);
        card.appendChild(header);

        if (doc.instructions) {
            const info = document.createElement('div');
            info.className = 'text-muted small mb-2';
            info.textContent = doc.instructions;
            card.appendChild(info);
        }

        const input = document.createElement('input');
        input.type = 'file';
        input.className = 'form-control';
        input.id = 'doc_' + doc.id;
        input.name = 'doc_' + doc.id;
        if (doc.mandatory) {
            input.required = true;
        }
        const acceptList = (doc.allowedTypes || 'PDF,JPG,PNG')
            .split(',')
            .map(function (t) {
                const v = t.trim().toLowerCase();
                if (v === 'pdf') return '.pdf,application/pdf';
                if (v === 'jpg' || v === 'jpeg') return '.jpg,.jpeg,image/jpeg';
                if (v === 'png') return '.png,image/png';
                return '';
            })
            .filter(Boolean)
            .join(',');
        if (acceptList) {
            input.accept = acceptList;
        }
        card.appendChild(input);

        const meta = document.createElement('div');
        meta.className = 'form-text';
        meta.textContent = 'Allowed: ' + (doc.allowedTypes || 'PDF,JPG,PNG') + ' | Max size: ' + doc.maxSizeKb + ' KB';
        card.appendChild(meta);

        return card;
    }

    function initDynamicServiceChecklist() {
        const select = document.getElementById('serviceSelect');
        const container = document.getElementById('dynamicChecklistContainer');
        if (!select || !container) {
            return;
        }
        const baseUrl = container.getAttribute('data-checklist-url');
        if (!baseUrl) {
            return;
        }

        select.addEventListener('change', function () {
            const serviceId = select.value;
            if (!serviceId) {
                clearElement(container);
                return;
            }
            const loading = document.createElement('div');
            loading.className = 'text-muted small';
            loading.textContent = 'Loading required documents checklist from server...';
            clearElement(container);
            container.appendChild(loading);

            fetch(baseUrl + '?format=json&id=' + encodeURIComponent(serviceId), {
                credentials: 'same-origin',
                headers: { 'Accept': 'application/json' }
            })
                .then(function (resp) {
                    if (!resp.ok) {
                        throw new Error('HTTP ' + resp.status);
                    }
                    return resp.json();
                })
                .then(function (docs) {
                    clearElement(container);
                    if (!Array.isArray(docs) || docs.length === 0) {
                        const empty = document.createElement('div');
                        empty.className = 'alert alert-info mb-0';
                        empty.textContent = 'No specific documents are configured for this service.';
                        container.appendChild(empty);
                        return;
                    }
                    docs.forEach(function (doc) {
                        container.appendChild(createDocInputCard(doc));
                    });
                })
                .catch(function () {
                    clearElement(container);
                    const err = document.createElement('div');
                    err.className = 'alert alert-warning mb-0';
                    err.textContent = 'Unable to load checklist dynamically. Please reload the page.';
                    container.appendChild(err);
                });
        });
    }

    function initPasswordConfirmValidation() {
        const forms = document.querySelectorAll('form[data-validate-password="true"]');
        forms.forEach(function (form) {
            const pw = form.querySelector('input[name="password"]');
            const confirm = form.querySelector('input[name="confirmPassword"]');
            if (!pw || !confirm) {
                return;
            }

            // Clear custom validity as soon as the user edits either field.
            // Without this, HTML5 constraint validation blocks future submit events
            // even after the user fixes the mismatch!
            function clearAndCheck() {
                confirm.setCustomValidity('');
                if (confirm.value.length > 0 && pw.value !== confirm.value) {
                    confirm.setCustomValidity('Passwords do not match.');
                }
            }

            pw.addEventListener('input', clearAndCheck);
            confirm.addEventListener('input', clearAndCheck);

            form.addEventListener('submit', function (event) {
                clearAndCheck();
                if (!confirm.checkValidity()) {
                    event.preventDefault();
                    confirm.reportValidity();
                }
            });
        });
    }

    function initConfirmForms() {
        const forms = document.querySelectorAll('form[data-confirm]');
        forms.forEach(function (form) {
            form.addEventListener('submit', function (event) {
                const msg = form.getAttribute('data-confirm');
                if (msg && !window.confirm(msg)) {
                    event.preventDefault();
                }
            });
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        initDynamicServiceChecklist();
        initPasswordConfirmValidation();
        initConfirmForms();
    });
})();
