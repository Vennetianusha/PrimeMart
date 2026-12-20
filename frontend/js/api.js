// PrimeMart Shared API Client & UI Helpers
const PM = (() => {
    const GUEST_CART_KEY = 'primemart_guest_cart';
    const GUEST_BUDGET_KEY = 'primemart_guest_budget';
    const GUEST_RECENT_KEY = 'primemart_guest_recent';

    function resolveUrl(url) {
        const base = (window.PRIMEMART_API_BASE || '').replace(/\/+$/, '');
        if (!base || /^https?:\/\//i.test(url)) return url;
        return base + url;
    }

    function getCookie(name) {
        const match = document.cookie.match(new RegExp('(^| )' + name + '=([^;]+)'));
        return match ? decodeURIComponent(match[2]) : null;
    }

    async function ensureCsrfToken() {
        let token = getCookie('XSRF-TOKEN');
        if (!token) {
            try {
                const res = await fetch(resolveUrl('/api/csrf'), { credentials: 'include' });
                if (res.ok) {
                    const data = await res.json();
                    token = data.token;
                }
            } catch (e) { /* ignore */ }
        }
        return token;
    }

    async function api(url, options = {}) {
        const method = (options.method || 'GET').toUpperCase();
        const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});

        if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(method)) {
            const csrf = await ensureCsrfToken();
            if (csrf) {
                headers['X-XSRF-TOKEN'] = csrf;
            }
        }

        const res = await fetch(resolveUrl(url), {
            method,
            headers,
            credentials: 'include',
            body: options.body !== undefined ? JSON.stringify(options.body) : undefined
        });

        if (res.status === 204) return null;

        const text = await res.text();
        let data = null;
        try {
            data = text ? JSON.parse(text) : null;
        } catch (e) {
            data = text;
        }

        if (!res.ok) {
            const message = (data && data.message) ? data.message : `Request failed (${res.status})`;
            const err = new Error(message);
            err.status = res.status;
            err.data = data;
            throw err;
        }
        return data;
    }

    function formatINR(value) {
        const num = Number(value || 0);
        return '₹' + num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function toast(message, type = 'success') {
        let container = document.getElementById('pm-toast-container');
        if (!container) {
            container = document.createElement('div');
            container.id = 'pm-toast-container';
            document.body.appendChild(container);
        }
        const colors = {
            success: 'text-bg-success',
            danger: 'text-bg-danger',
            warning: 'text-bg-warning',
            info: 'text-bg-primary'
        };
        const el = document.createElement('div');
        el.className = `toast align-items-center ${colors[type] || 'text-bg-dark'} border-0 show`;
        el.setAttribute('role', 'alert');
        el.innerHTML = `
            <div class="d-flex">
                <div class="toast-body fw-medium">${escapeHtml(message)}</div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" aria-label="Close"></button>
            </div>`;
        el.querySelector('.btn-close').onclick = () => el.remove();
        container.appendChild(el);
        setTimeout(() => el.remove(), 4000);
    }

    function getGuestCart() {
        try {
            return JSON.parse(localStorage.getItem(GUEST_CART_KEY) || '[]');
        } catch { return []; }
    }

    function setGuestCart(items) {
        localStorage.setItem(GUEST_CART_KEY, JSON.stringify(items));
    }

    function getGuestBudget() {
        const val = localStorage.getItem(GUEST_BUDGET_KEY);
        return val ? Number(val) : 2000;
    }

    function setGuestBudget(amount) {
        localStorage.setItem(GUEST_BUDGET_KEY, String(amount || 0));
    }

    function addGuestRecent(productId) {
        try {
            let list = JSON.parse(localStorage.getItem(GUEST_RECENT_KEY) || '[]');
            list = [productId, ...list.filter(id => id !== productId)].slice(0, 8);
            localStorage.setItem(GUEST_RECENT_KEY, JSON.stringify(list));
        } catch { /* ignore */ }
    }

    function productImgFallback(img, categoryName = '') {
        img.onerror = null;
        const cat = String(categoryName || img.dataset.category || '').toLowerCase();
        if (cat.includes('fruit') || cat.includes('veg')) img.src = '/images/products/apple.jpg';
        else if (cat.includes('dairy')) img.src = '/images/products/milk.jpg';
        else if (cat.includes('snack')) img.src = '/images/products/noodles.jpg';
        else if (cat.includes('bever')) img.src = '/images/products/tea.jpg';
        else if (cat.includes('grocer')) img.src = '/images/products/rice.jpg';
        else if (cat.includes('bakery')) img.src = '/images/products/bread.svg';
        else if (cat.includes('personal')) img.src = '/images/products/shampoo.svg';
        else if (cat.includes('house')) img.src = '/images/products/detergent.svg';
        else img.src = '/images/products/default.svg';
    }

    return {
        api,
        formatINR,
        escapeHtml,
        toast,
        getGuestCart,
        setGuestCart,
        getGuestBudget,
        setGuestBudget,
        addGuestRecent,
        productImgFallback
    };
})();
