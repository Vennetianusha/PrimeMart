// PrimeMart Public Customer Storefront Logic
let currentUser = null;
let allCategories = [];
let allProducts = [];
let wishlistIds = new Set();
let selectedCategoryId = null;
let currentCart = { items: [], totalItems: 0, subtotal: 0, discountTotal: 0, estimatedTax: 0, totalAmount: 0, budgetAmount: 2000 };
let pendingCheckoutAfterLogin = false;

document.addEventListener('DOMContentLoaded', async () => {
    document.getElementById('searchForm').addEventListener('submit', e => {
        e.preventDefault();
        loadProducts();
        document.getElementById('productsSection').scrollIntoView({ behavior: 'smooth' });
    });
    document.getElementById('loginForm').addEventListener('submit', handleLogin);
    document.getElementById('registerForm').addEventListener('submit', handleRegister);
    document.getElementById('reportForm').addEventListener('submit', handleReportSubmit);

    await Promise.all([loadCategories(), loadOffers(), loadCurrentUser()]);
    await loadProducts();
    await loadCart();
    renderRecentlyViewed();
});

async function loadCurrentUser() {
    try {
        currentUser = await PM.api('/api/auth/me');
        updateAccountMenu();
        const wl = await PM.api('/api/wishlist');
        wishlistIds = new Set(wl.map(p => p.id));
    } catch {
        currentUser = null;
        updateAccountMenu();
    }
}

function updateAccountMenu() {
    const btn = document.getElementById('accountMenuBtn');
    const menu = document.getElementById('accountDropdown');
    if (!currentUser) {
        btn.innerHTML = `<i class="bi bi-person-circle me-1"></i>Account`;
        menu.innerHTML = `
            <li><button class="dropdown-item" onclick="openAuthModal('login')"><i class="bi bi-box-arrow-in-right me-2 text-success"></i>Customer Login</button></li>
            <li><button class="dropdown-item" onclick="openAuthModal('register')"><i class="bi bi-person-plus me-2 text-primary"></i>Customer Registration</button></li>
            <li><hr class="dropdown-divider"></li>
            <li><a class="dropdown-item" href="/admin/index.html"><i class="bi bi-shield-lock me-2 text-primary"></i>Admin Login</a></li>
            <li><a class="dropdown-item" href="/staff/index.html"><i class="bi bi-person-badge me-2 text-warning"></i>Staff Login</a></li>`;
        return;
    }
    const shortName = currentUser.fullName.split(' ')[0];
    btn.innerHTML = `<i class="bi bi-person-check-fill text-success me-1"></i>${PM.escapeHtml(shortName)}`;
    const roleLinks = [];
    if (currentUser.roles?.includes('ADMIN')) roleLinks.push(`<li><a class="dropdown-item" href="/admin/index.html"><i class="bi bi-speedometer2 me-2 text-primary"></i>Admin Dashboard</a></li>`);
    if (currentUser.roles?.includes('STAFF') || currentUser.roles?.includes('ADMIN')) roleLinks.push(`<li><a class="dropdown-item" href="/staff/index.html"><i class="bi bi-shop me-2 text-warning"></i>Staff Dashboard</a></li>`);
    menu.innerHTML = `
        <li class="px-3 py-2 small text-muted">${PM.escapeHtml(currentUser.email)}</li>
        <li><hr class="dropdown-divider my-1"></li>
        <li><button class="dropdown-item" onclick="openCustomerPanel('orders')"><i class="bi bi-receipt me-2 text-success"></i>My Orders</button></li>
        <li><button class="dropdown-item" onclick="openCustomerPanel('wishlist')"><i class="bi bi-heart me-2 text-danger"></i>Wishlist</button></li>
        <li><button class="dropdown-item" onclick="openCustomerPanel('lists')"><i class="bi bi-list-check me-2 text-primary"></i>Shopping Lists</button></li>
        <li><button class="dropdown-item" onclick="openCustomerPanel('profile')"><i class="bi bi-person-gear me-2"></i>Profile</button></li>
        ${roleLinks.length ? `<li><hr class="dropdown-divider my-1"></li>${roleLinks.join('')}` : ''}
        <li><hr class="dropdown-divider my-1"></li>
        <li><button class="dropdown-item text-danger" onclick="handleLogout()"><i class="bi bi-box-arrow-right me-2"></i>Logout</button></li>`;
}

async function loadCategories() {
    try {
        allCategories = await PM.api('/api/categories');
        const strip = document.getElementById('categoryStrip');
        strip.innerHTML = `
            <div class="pm-category-chip ${selectedCategoryId === null ? 'active' : ''}" onclick="selectCategory(null)">
                <i class="bi bi-grid-fill text-success"></i> All
            </div>` +
            allCategories.map(c => `
                <div class="pm-category-chip ${selectedCategoryId === c.id ? 'active' : ''}" onclick="selectCategory(${c.id})">
                    <i class="bi ${PM.escapeHtml(c.icon || 'bi-tag-fill')} text-primary"></i>
                    ${PM.escapeHtml(c.name)}
                </div>`).join('');
    } catch (e) {
        PM.toast('Failed to load categories', 'danger');
    }
}

function selectCategory(catId) {
    selectedCategoryId = catId;
    const cat = allCategories.find(c => c.id === catId);
    document.getElementById('activeFilterLabel').textContent = cat ? cat.name : 'All Products';
    loadCategories();
    loadProducts();
    document.getElementById('productsSection').scrollIntoView({ behavior: 'smooth' });
}

async function loadOffers() {
    try {
        const offers = await PM.api('/api/offers/active');
        const grid = document.getElementById('offersGrid');
        if (!offers.length) {
            grid.innerHTML = `<div class="col-12 text-muted small">No active offers right now. Check back soon!</div>`;
            return;
        }
        grid.innerHTML = offers.slice(0, 4).map(o => `
            <div class="col-md-6 col-lg-3">
                <div class="card border-0 shadow-sm rounded-4 h-100" style="background: linear-gradient(135deg,#FFF7ED 0%,#FFFFFF 100%); border-left: 4px solid #F97316 !important;">
                    <div class="card-body d-flex flex-column">
                        <div class="d-flex justify-content-between align-items-center mb-2">
                            <span class="badge bg-danger rounded-pill">${Number(o.discountPercent)}% OFF</span>
                            <small class="text-muted">Till ${PM.escapeHtml(o.endDate)}</small>
                        </div>
                        <h6 class="fw-bold mb-1">${PM.escapeHtml(o.title)}</h6>
                        <div class="small text-muted mb-2">${PM.escapeHtml(o.productName)}</div>
                        <div class="mt-auto d-flex justify-content-between align-items-center">
                            <div>
                                <span class="fw-bold text-success fs-6">${PM.formatINR(o.discountedPrice)}</span>
                                <small class="text-muted text-decoration-line-through ms-1">${PM.formatINR(o.originalPrice)}</small>
                            </div>
                            <button class="btn btn-sm pm-btn-accent" onclick="addToCart(${o.productId}, 1)">Add</button>
                        </div>
                    </div>
                </div>
            </div>`).join('');
    } catch {
        document.getElementById('offersGrid').innerHTML = '';
    }
}

async function loadProducts() {
    const search = document.getElementById('searchInput').value.trim();
    const minPrice = document.getElementById('minPriceInput').value;
    const maxPrice = document.getElementById('maxPriceInput').value;
    const inStockOnly = document.getElementById('inStockOnly').checked;

    const params = new URLSearchParams();
    if (selectedCategoryId) params.set('categoryId', selectedCategoryId);
    if (search) params.set('search', search);
    if (minPrice) params.set('minPrice', minPrice);
    if (maxPrice) params.set('maxPrice', maxPrice);
    if (inStockOnly) params.set('inStockOnly', 'true');

    try {
        allProducts = await PM.api('/api/products?' + params.toString());
        document.getElementById('productCountLabel').textContent = `${allProducts.length} item${allProducts.length === 1 ? '' : 's'}`;
        renderProducts(allProducts);
        if (!selectedCategoryId && !search && !minPrice && !maxPrice && !inStockOnly) {
            renderFeatured(allProducts);
        }
    } catch (e) {
        document.getElementById('productsGrid').innerHTML = `<div class="col-12 alert alert-danger">Unable to load products: ${PM.escapeHtml(e.message)}</div>`;
    }
}

function resetFilters() {
    selectedCategoryId = null;
    document.getElementById('searchInput').value = '';
    document.getElementById('minPriceInput').value = '';
    document.getElementById('maxPriceInput').value = '';
    document.getElementById('inStockOnly').checked = false;
    document.getElementById('activeFilterLabel').textContent = 'All Products';
    loadCategories();
    loadProducts();
}

function getImageQualityTier(p) {
    const url = String(p.imageUrl || '').trim().toLowerCase();
    if (!url || url.includes('needs-image') || url.includes('default.svg')) return 3; // Missing / Pending
    if (url.endsWith('.jpg') || url.endsWith('.jpeg') || url.endsWith('.png') || url.endsWith('.webp')) return 1; // Real / Studio Photo
    if (url.endsWith('.svg')) return 2; // Illustration / Cartoon
    return 3;
}

function renderProducts(list) {
    const grid = document.getElementById('productsGrid');
    if (!list.length) {
        grid.innerHTML = `
            <div class="col-12 text-center py-5">
                <i class="bi bi-search fs-1 text-muted"></i>
                <h5 class="mt-2 fw-semibold">No matching products found</h5>
                <p class="text-muted small">Try clearing your filters or searching another brand or item.</p>
                <button class="btn btn-outline-primary btn-sm" onclick="resetFilters()">Reset Filters</button>
            </div>`;
        return;
    }

    const sorted = [...list].sort((a, b) => getImageQualityTier(a) - getImageQualityTier(b) || (a.name || '').localeCompare(b.name || ''));

    grid.innerHTML = sorted.map(p => {
        const hasDiscount = Number(p.discountPercent) > 0;
        const inStock = p.currentStock > 0 && p.shelfAvailable;
        const wished = wishlistIds.has(p.id);
        const locShort = p.location ? `${p.location.aisleCode} • ${p.location.shelfCode}` : 'Store Main Floor';
        return `
        <div class="col-sm-6 col-md-4 col-lg-3">
            <div class="pm-product-card">
                <div class="pm-product-img-wrap" style="cursor:pointer" onclick="viewProductDetails(${p.id})">
                    ${hasDiscount ? `<span class="pm-discount-badge">-${Number(p.discountPercent)}%</span>` : ''}
                    <button class="pm-wish-btn ${wished ? 'active' : ''}" onclick="event.stopPropagation(); toggleWishlist(${p.id})" title="Wishlist">
                        <i class="bi ${wished ? 'bi-heart-fill' : 'bi-heart'}"></i>
                    </button>
                    <img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" alt="${PM.escapeHtml(p.name)}" data-category="${PM.escapeHtml(p.categoryName || '')}" loading="lazy" onerror="PM.productImgFallback(this)">
                </div>
                <div class="p-3 d-flex flex-column flex-grow-1">
                    <div class="d-flex justify-content-between align-items-center mb-1">
                        <span class="small fw-semibold text-muted">${PM.escapeHtml(p.brand)}</span>
                        <span class="badge ${inStock ? (p.lowStock ? 'bg-warning-subtle text-warning-emphasis' : 'bg-success-subtle text-success-emphasis') : 'bg-danger-subtle text-danger-emphasis'}">
                            ${inStock ? (p.lowStock ? `Low: ${p.currentStock}` : `In Stock (${p.currentStock})`) : 'Out of Stock'}
                        </span>
                    </div>
                    <h6 class="fw-bold mb-1" style="cursor:pointer" onclick="viewProductDetails(${p.id})">${PM.escapeHtml(p.name)}</h6>
                    <div class="small text-muted mb-1">Pack: ${PM.escapeHtml(p.unit || 'unit')}</div>
                    <div class="mb-2">
                        <span class="pm-location-pill"><i class="bi bi-geo-alt-fill text-danger"></i>${PM.escapeHtml(locShort)}</span>
                    </div>
                    <div class="mt-auto">
                        <div class="mb-2">
                            <span class="fw-bold fs-5 text-dark">${PM.formatINR(p.discountedPrice)}</span>
                            ${hasDiscount ? `<small class="text-muted text-decoration-line-through ms-1">${PM.formatINR(p.sellingPrice)}</small>` : ''}
                        </div>
                        <div class="d-flex gap-1">
                            <button class="btn pm-btn-primary btn-sm flex-grow-1" ${inStock ? '' : 'disabled'} onclick="addToCart(${p.id}, 1)">
                                <i class="bi bi-cart-plus me-1"></i>${inStock ? 'Add' : 'Unavailable'}
                            </button>
                            <button class="btn btn-outline-secondary btn-sm" onclick="viewProductDetails(${p.id})" title="View Details">
                                <i class="bi bi-eye"></i>
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        </div>`;
    }).join('');
}

async function viewProductDetails(productId) {
    try {
        const p = await PM.api(`/api/products/${productId}`);
        PM.addGuestRecent(productId);
        if (currentUser) {
            PM.api(`/api/recently-viewed/${productId}`, { method: 'POST' }).catch(() => {});
        }
        renderRecentlyViewed();

        const loc = p.location;
        const hasDiscount = Number(p.discountPercent) > 0;
        const inStock = p.currentStock > 0 && p.shelfAvailable;

        document.getElementById('pdName').textContent = p.name;
        document.getElementById('pdBody').innerHTML = `
            <div class="row g-4">
                <div class="col-md-5 text-center">
                    <div class="bg-light rounded-4 p-4">
                        <img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" class="img-fluid" style="max-height:220px" onerror="PM.productImgFallback(this)">
                    </div>
                </div>
                <div class="col-md-7">
                    <div class="d-flex justify-content-between align-items-center mb-1">
                        <span class="badge bg-primary-subtle text-primary">${PM.escapeHtml(p.categoryName)}</span>
                        <small class="text-muted">SKU: ${PM.escapeHtml(p.sku)}</small>
                    </div>
                    <h4 class="fw-bold mb-1">${PM.escapeHtml(p.name)}</h4>
                    <div class="text-muted mb-2">Brand: <strong>${PM.escapeHtml(p.brand)}</strong> • Pack: ${PM.escapeHtml(p.unit || 'unit')}</div>
                    <div class="mb-3">
                        <span class="fs-3 fw-bold text-success">${PM.formatINR(p.discountedPrice)}</span>
                        ${hasDiscount ? `<span class="text-muted text-decoration-line-through ms-2">${PM.formatINR(p.sellingPrice)}</span>
                        <span class="badge bg-warning text-dark ms-2">${Number(p.discountPercent)}% OFF (${PM.escapeHtml(p.offerTitle)})</span>
                        <div class="small text-muted">Offer valid through ${PM.escapeHtml(p.offerEndDate)}</div>` : ''}
                    </div>
                    <p class="text-secondary small">${PM.escapeHtml(p.description || 'Quality hypermarket product available at PrimeMart.')}</p>
                    <div class="card bg-light border-0 rounded-3 p-3 mb-3">
                        <div class="fw-bold small text-primary mb-1"><i class="bi bi-geo-alt-fill text-danger me-1"></i>In-Store Shelf Location</div>
                        ${loc ? `
                            <div class="row g-1 small">
                                <div class="col-6">Floor: <strong>${PM.escapeHtml(loc.floorName)}</strong></div>
                                <div class="col-6">Aisle: <strong>${PM.escapeHtml(loc.aisleCode)}</strong></div>
                                <div class="col-6">Side: <strong>${PM.escapeHtml(loc.side)} Side</strong></div>
                                <div class="col-6">Rack: <strong>${PM.escapeHtml(loc.rackCode)}</strong></div>
                                <div class="col-6">Shelf: <strong>${PM.escapeHtml(loc.shelfCode)}</strong></div>
                                <div class="col-6">Shelf Status: <strong>${PM.escapeHtml(loc.shelfStatus)}</strong></div>
                            </div>` : `<div class="small text-muted">Location assignment pending.</div>`}
                        <div class="mt-2 pt-2 border-top small">
                            Recorded Inventory Stock: <strong>${p.currentStock}</strong> unit(s)
                        </div>
                    </div>
                    <div class="d-flex flex-wrap align-items-center gap-2">
                        <div class="input-group input-group-sm" style="width:120px;">
                            <button class="btn btn-outline-secondary" type="button" onclick="const q=document.getElementById('pdQty'); q.value=Math.max(1,Number(q.value)-1);">-</button>
                            <input type="number" class="form-control text-center fw-semibold" id="pdQty" value="1" min="1" max="${Math.max(1, p.currentStock)}">
                            <button class="btn btn-outline-secondary" type="button" onclick="const q=document.getElementById('pdQty'); q.value=Math.min(${Math.max(1, p.currentStock)},Number(q.value)+1);">+</button>
                        </div>
                        <button class="btn pm-btn-primary px-4" ${inStock ? '' : 'disabled'} onclick="addToCart(${p.id}, Number(document.getElementById('pdQty').value || 1)); bootstrap.Modal.getInstance(document.getElementById('productDetailModal')).hide();">
                            <i class="bi bi-cart-plus me-1"></i>Add to Cart
                        </button>
                        <button class="btn btn-outline-danger btn-sm" onclick="openReportModal(${p.id}, '${PM.escapeHtml(p.name)}', '${PM.escapeHtml(loc ? loc.formattedLocation : '')}')">
                            <i class="bi bi-flag me-1"></i>Report Issue
                        </button>
                    </div>
                </div>
            </div>`;
        new bootstrap.Modal(document.getElementById('productDetailModal')).show();
    } catch (e) {
        PM.toast(e.message, 'danger');
    }
}

// --- Cart & Smart Budget Assistant ---
async function loadCart() {
    if (currentUser) {
        try {
            currentCart = await PM.api('/api/cart');
            if (!currentCart.budgetAmount) {
                currentCart.budgetAmount = PM.getGuestBudget();
            }
            renderCart();
            return;
        } catch { /* fallback to guest */ }
    }
    const guestItems = PM.getGuestCart();
    let subtotal = 0, discountTotal = 0, totalItems = 0;
    const enriched = [];
    for (const gi of guestItems) {
        const p = allProducts.find(x => x.id === gi.productId);
        if (!p) continue;
        const lineSub = Number(p.sellingPrice) * gi.quantity;
        const lineTot = Number(p.discountedPrice) * gi.quantity;
        const lineDisc = lineSub - lineTot;
        subtotal += lineSub;
        discountTotal += lineDisc;
        totalItems += gi.quantity;
        enriched.push({
            productId: p.id, name: p.name, brand: p.brand, imageUrl: p.imageUrl,
            quantity: gi.quantity, availableStock: p.currentStock,
            unitPrice: p.sellingPrice, effectivePrice: p.discountedPrice, lineTotal: lineTot
        });
    }
    const net = subtotal - discountTotal;
    const tax = Number((net * 0.05).toFixed(2));
    const total = net + tax;
    const budget = PM.getGuestBudget();
    currentCart = {
        items: enriched, totalItems, subtotal, discountTotal,
        estimatedTax: tax, totalAmount: total, budgetAmount: budget,
        remainingBudget: Math.max(0, budget - total),
        overBudgetAmount: Math.max(0, total - budget),
        overBudget: budget > 0 && total > budget
    };
    renderCart();
}

async function addToCart(productId, qty) {
    if (currentUser) {
        try {
            currentCart = await PM.api('/api/cart/items', { method: 'POST', body: { productId, quantity: qty } });
            renderCart();
            PM.toast('Added to cart!', 'success');
            return;
        } catch (e) {
            PM.toast(e.message, 'danger');
            return;
        }
    }
    const p = allProducts.find(x => x.id === productId);
    const items = PM.getGuestCart();
    const existing = items.find(i => i.productId === productId);
    const nextQty = (existing ? existing.quantity : 0) + qty;
    if (p && nextQty > p.currentStock) {
        PM.toast(`Only ${p.currentStock} unit(s) available for ${p.name}`, 'warning');
        return;
    }
    if (existing) existing.quantity = nextQty;
    else items.push({ productId, quantity: qty });
    PM.setGuestCart(items);
    await loadCart();
    PM.toast('Added to cart!', 'success');
}

async function updateCartQty(productId, qty) {
    if (currentUser) {
        try {
            currentCart = await PM.api(`/api/cart/items/${productId}?quantity=${qty}`, { method: 'PUT' });
            renderCart();
            return;
        } catch (e) { PM.toast(e.message, 'danger'); return; }
    }
    let items = PM.getGuestCart();
    if (qty <= 0) items = items.filter(i => i.productId !== productId);
    else {
        const target = items.find(i => i.productId === productId);
        if (target) target.quantity = qty;
    }
    PM.setGuestCart(items);
    await loadCart();
}

async function removeFromCart(productId) {
    if (currentUser) {
        currentCart = await PM.api(`/api/cart/items/${productId}`, { method: 'DELETE' });
        renderCart();
        return;
    }
    PM.setGuestCart(PM.getGuestCart().filter(i => i.productId !== productId));
    await loadCart();
}

async function saveBudget() {
    const val = Math.max(0, Number(document.getElementById('budgetInput').value || 0));
    PM.setGuestBudget(val);
    if (currentUser) {
        try {
            currentCart = await PM.api('/api/cart/budget', { method: 'PUT', body: { budgetAmount: val } });
        } catch { /* ignore */ }
    } else {
        await loadCart();
    }
    renderCart();
    PM.toast(`Shopping budget set to ${PM.formatINR(val)}`, 'info');
}

function renderCart() {
    document.getElementById('cartBadge').textContent = currentCart.totalItems || 0;
    document.getElementById('cartSubtotal').textContent = PM.formatINR(currentCart.subtotal);
    document.getElementById('cartDiscount').textContent = '-' + PM.formatINR(currentCart.discountTotal);
    document.getElementById('cartTax').textContent = PM.formatINR(currentCart.estimatedTax);
    document.getElementById('cartTotal').textContent = PM.formatINR(currentCart.totalAmount);

    const budget = Number(currentCart.budgetAmount || PM.getGuestBudget() || 0);
    const total = Number(currentCart.totalAmount || 0);
    document.getElementById('budgetInput').value = budget;
    document.getElementById('budgetCartTotal').textContent = PM.formatINR(total);

    const pct = budget > 0 ? Math.min(100, Math.round((total / budget) * 100)) : 0;
    const bar = document.getElementById('budgetProgressBar');
    const box = document.getElementById('budgetBox');
    const statusText = document.getElementById('budgetStatusText');
    const alertBox = document.getElementById('overBudgetAlert');

    bar.style.width = pct + '%';
    if (budget > 0 && total > budget) {
        bar.className = 'progress-bar bg-danger';
        box.classList.add('over-budget');
        statusText.className = 'fw-semibold text-danger';
        statusText.textContent = `Over by ${PM.formatINR(total - budget)}`;
        alertBox.classList.remove('d-none');
        document.getElementById('overBudgetText').textContent = `You exceeded your budget by ${PM.formatINR(total - budget)}. You can still proceed or adjust items.`;
    } else {
        bar.className = pct >= 85 ? 'progress-bar bg-warning' : 'progress-bar bg-success';
        box.classList.remove('over-budget');
        statusText.className = 'fw-semibold text-success';
        statusText.textContent = budget > 0 ? `Remaining: ${PM.formatINR(budget - total)}` : 'No budget limit';
        alertBox.classList.add('d-none');
    }

    const container = document.getElementById('cartItemsContainer');
    if (!currentCart.items || !currentCart.items.length) {
        container.innerHTML = `<div class="text-center text-muted py-5"><i class="bi bi-bag fs-1"></i><p class="mt-2 mb-0">Your cart is empty.</p></div>`;
        document.getElementById('proceedCheckoutBtn').disabled = true;
        return;
    }
    document.getElementById('proceedCheckoutBtn').disabled = false;
    container.innerHTML = currentCart.items.map(item => `
        <div class="d-flex gap-2 align-items-center border-bottom pb-2 mb-2">
            <img src="${PM.escapeHtml(item.imageUrl || '/images/products/default.svg')}" width="50" height="50" class="rounded bg-light p-1" onerror="PM.productImgFallback(this)">
            <div class="flex-grow-1 min-w-0">
                <div class="fw-semibold small text-truncate">${PM.escapeHtml(item.name)}</div>
                <div class="text-muted small">${PM.formatINR(item.effectivePrice)} × ${item.quantity}</div>
            </div>
            <div class="btn-group btn-group-sm">
                <button class="btn btn-outline-secondary" onclick="updateCartQty(${item.productId}, ${item.quantity - 1})">-</button>
                <button class="btn btn-outline-secondary disabled text-dark">${item.quantity}</button>
                <button class="btn btn-outline-secondary" onclick="updateCartQty(${item.productId}, ${item.quantity + 1})">+</button>
            </div>
            <button class="btn btn-sm btn-link text-danger p-0 ms-1" onclick="removeFromCart(${item.productId})"><i class="bi bi-trash"></i></button>
        </div>`).join('');
}

// --- Auth ---
function openAuthModal(tab = 'login') {
    switchAuthTab(tab);
    new bootstrap.Modal(document.getElementById('authModal')).show();
}

function switchAuthTab(tab) {
    const isLogin = tab === 'login';
    document.getElementById('authModalTitle').textContent = isLogin ? 'Customer Login' : 'Customer Registration';
    document.getElementById('tabLoginBtn').classList.toggle('active', isLogin);
    document.getElementById('tabRegisterBtn').classList.toggle('active', !isLogin);
    document.getElementById('loginForm').classList.toggle('d-none', !isLogin);
    document.getElementById('registerForm').classList.toggle('d-none', isLogin);
}

async function handleLogin(e) {
    e.preventDefault();
    try {
        currentUser = await PM.api('/api/auth/login', {
            method: 'POST',
            body: {
                email: document.getElementById('loginEmail').value.trim(),
                password: document.getElementById('loginPassword').value
            }
        });
        await syncGuestCartAfterAuth();
        bootstrap.Modal.getInstance(document.getElementById('authModal')).hide();
        updateAccountMenu();
        PM.toast(`Welcome back, ${currentUser.fullName}!`, 'success');
        if (pendingCheckoutAfterLogin) {
            pendingCheckoutAfterLogin = false;
            openCheckoutModal();
        }
    } catch (err) {
        PM.toast(err.message, 'danger');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    const pwd = document.getElementById('regPassword').value;
    const confirmPwd = document.getElementById('regConfirmPassword').value;
    if (pwd !== confirmPwd) {
        PM.toast('Passwords do not match. Please re-enter.', 'warning');
        return;
    }
    try {
        currentUser = await PM.api('/api/auth/register', {
            method: 'POST',
            body: {
                fullName: document.getElementById('regName').value.trim(),
                email: document.getElementById('regEmail').value.trim(),
                phone: document.getElementById('regPhone').value.trim(),
                password: document.getElementById('regPassword').value,
                address: document.getElementById('regAddress').value.trim(),
                city: document.getElementById('regCity').value.trim(),
                pincode: document.getElementById('regPincode').value.trim()
            }
        });
        await syncGuestCartAfterAuth();
        bootstrap.Modal.getInstance(document.getElementById('authModal')).hide();
        updateAccountMenu();
        PM.toast('Account created! Welcome to PrimeMart.', 'success');
        if (pendingCheckoutAfterLogin) {
            pendingCheckoutAfterLogin = false;
            openCheckoutModal();
        }
    } catch (err) {
        PM.toast(err.message, 'danger');
    }
}

async function syncGuestCartAfterAuth() {
    const guest = PM.getGuestCart();
    if (guest.length > 0) {
        currentCart = await PM.api('/api/cart/sync', { method: 'POST', body: guest });
        PM.setGuestCart([]);
    } else {
        await loadCart();
    }
    try {
        const wl = await PM.api('/api/wishlist');
        wishlistIds = new Set(wl.map(p => p.id));
    } catch { /* ignore */ }
    renderCart();
    renderProducts(allProducts);
}

async function handleLogout() {
    await PM.api('/api/auth/logout', { method: 'POST' });
    currentUser = null;
    wishlistIds.clear();
    updateAccountMenu();
    await loadCart();
    renderProducts(allProducts);
    PM.toast('Signed out successfully.', 'info');
}

// --- Checkout & Simulated Payment ---
function startCheckout() {
    const drawer = bootstrap.Offcanvas.getInstance(document.getElementById('cartDrawer'));
    if (drawer) drawer.hide();
    if (!currentUser) {
        pendingCheckoutAfterLogin = true;
        PM.toast('Please log in or register to complete your order.', 'info');
        openAuthModal('login');
        return;
    }
    openCheckoutModal();
}

function openCheckoutModal() {
    const body = document.getElementById('checkoutBody');
    const addr = [currentUser.address, currentUser.city, currentUser.pincode].filter(Boolean).join(', ');
    body.innerHTML = `
        <div class="mb-3">
            <label class="form-label small fw-semibold">Delivery / Pickup Address</label>
            <textarea class="form-control" id="coAddress" rows="2" placeholder="Enter delivery address">${PM.escapeHtml(addr)}</textarea>
        </div>
        <div class="mb-3">
            <label class="form-label small fw-semibold">Payment Method</label>
            <div class="list-group">
                <label class="list-group-item d-flex gap-2 align-items-center"><input class="form-check-input" type="radio" name="payMethod" value="UPI" checked><i class="bi bi-phone text-success"></i> UPI (PhonePe / GPay / Paytm)</label>
                <label class="list-group-item d-flex gap-2 align-items-center"><input class="form-check-input" type="radio" name="payMethod" value="CARD"><i class="bi bi-credit-card text-primary"></i> Credit / Debit Card</label>
                <label class="list-group-item d-flex gap-2 align-items-center"><input class="form-check-input" type="radio" name="payMethod" value="NET_BANKING"><i class="bi bi-bank text-secondary"></i> Net Banking</label>
                <label class="list-group-item d-flex gap-2 align-items-center"><input class="form-check-input" type="radio" name="payMethod" value="CASH_ON_PICKUP"><i class="bi bi-cash-coin text-warning"></i> Cash on Store Pickup</label>
            </div>
        </div>
        <div class="card bg-light border-0 rounded-3 p-3 mb-3">
            <div class="mb-2 border-bottom pb-2" style="max-height:130px;overflow-y:auto;">
                ${(currentCart.items || []).map(ci => `
                    <div class="d-flex align-items-center justify-content-between small mb-1">
                        <div class="d-flex align-items-center gap-2 text-truncate">
                            <img src="${PM.escapeHtml(ci.imageUrl || '/images/products/default.svg')}" width="30" height="24" class="rounded border bg-white" style="object-fit:contain" onerror="PM.productImgFallback(this)">
                            <span class="text-truncate">${PM.escapeHtml(ci.name)} × ${ci.quantity}</span>
                        </div>
                        <span class="fw-semibold ms-2">${PM.formatINR(ci.lineTotal)}</span>
                    </div>`).join('')}
            </div>
            <div class="d-flex justify-content-between small"><span>Items (${currentCart.totalItems})</span><span>${PM.formatINR(currentCart.subtotal)}</span></div>
            <div class="d-flex justify-content-between small text-success"><span>Offer Savings</span><span>-${PM.formatINR(currentCart.discountTotal)}</span></div>
            <div class="d-flex justify-content-between small text-muted"><span>GST (5%)</span><span>${PM.formatINR(currentCart.estimatedTax)}</span></div>
            <div class="d-flex justify-content-between fw-bold fs-5 border-top pt-2 mt-2"><span>Payable Amount</span><span class="text-success">${PM.formatINR(currentCart.totalAmount)}</span></div>
        </div>
        <div class="d-grid gap-2">
            <button class="btn pm-btn-primary py-2 fw-bold" id="payNowBtn" onclick="processOrderPayment(true)">
                Pay ${PM.formatINR(currentCart.totalAmount)}
            </button>
            <button class="btn btn-outline-danger btn-sm" onclick="processOrderPayment(false)">
                Simulate Declined Payment
            </button>
        </div>
        <div class="text-muted text-center mt-2" style="font-size:0.75rem;">Backend-verified payment workflow. No real money is transferred.</div>`;
    new bootstrap.Modal(document.getElementById('checkoutModal')).show();
}

async function processOrderPayment(simulateSuccess) {
    const method = document.querySelector('input[name="payMethod"]:checked')?.value || 'UPI';
    const address = document.getElementById('coAddress')?.value.trim();
    const btn = document.getElementById('payNowBtn');
    if (btn) { btn.disabled = true; btn.innerHTML = `<span class="spinner-border spinner-border-sm me-2"></span>Processing payment...`; }

    try {
        const order = await PM.api('/api/checkout/orders', {
            method: 'POST',
            body: { paymentMethod: method, shippingAddress: address }
        });
        const idempotencyKey = `pm-${order.id}-${Date.now()}`;
        const result = await PM.api('/api/checkout/pay', {
            method: 'POST',
            body: {
                saleId: order.id,
                paymentMethod: method,
                simulateSuccess,
                idempotencyKey
            }
        });

        const body = document.getElementById('checkoutBody');
        if (result.paymentStatus === 'SUCCESS') {
            body.innerHTML = `
                <div class="text-center py-3">
                    <div class="display-4 text-success mb-2"><i class="bi bi-check-circle-fill"></i></div>
                    <h4 class="fw-bold text-success">Payment Successful!</h4>
                    <p class="fw-semibold mb-1">Order Confirmed • Invoice #${PM.escapeHtml(result.invoiceNumber)}</p>
                    <p class="text-muted small mb-3">Amount Paid: <strong>${PM.formatINR(result.totalAmount)}</strong> via ${PM.escapeHtml(result.paymentMethod)}.<br>Inventory stock has been updated automatically.</p>
                    <button class="btn pm-btn-navy px-4" data-bs-dismiss="modal">Continue Shopping</button>
                    <button class="btn btn-outline-success px-3 ms-2" data-bs-dismiss="modal" onclick="openCustomerPanel('orders')">View Orders</button>
                </div>`;
            await loadCart();
            await loadProducts();
        } else {
            body.innerHTML = `
                <div class="text-center py-3">
                    <div class="display-4 text-danger mb-2"><i class="bi bi-x-circle-fill"></i></div>
                    <h4 class="fw-bold text-danger">Payment Failed</h4>
                    <p class="text-muted small mb-3">Invoice #${PM.escapeHtml(result.invoiceNumber)} was not charged and <strong>no inventory stock was deducted</strong>.</p>
                    <button class="btn pm-btn-primary px-4" onclick="openCheckoutModal()">Try Again</button>
                    <button class="btn btn-light px-3 ms-2" data-bs-dismiss="modal">Close</button>
                </div>`;
        }
    } catch (e) {
        PM.toast(e.message, 'danger');
        if (btn) { btn.disabled = false; btn.textContent = 'Pay Now'; }
    }
}

// --- Wishlist, Reports, Customer Panel ---
async function toggleWishlist(productId) {
    if (!currentUser) {
        PM.toast('Please sign in to save items to your wishlist.', 'info');
        openAuthModal('login');
        return;
    }
    try {
        if (wishlistIds.has(productId)) {
            await PM.api(`/api/wishlist/${productId}`, { method: 'DELETE' });
            wishlistIds.delete(productId);
            PM.toast('Removed from wishlist', 'info');
        } else {
            await PM.api(`/api/wishlist/${productId}`, { method: 'POST' });
            wishlistIds.add(productId);
            PM.toast('Saved to wishlist!', 'success');
        }
        renderProducts(allProducts);
    } catch (e) { PM.toast(e.message, 'danger'); }
}

function openReportModal(productId, name, loc) {
    if (!currentUser) {
        PM.toast('Please sign in to submit a shelf issue report.', 'info');
        openAuthModal('login');
        return;
    }
    document.getElementById('reportProductId').value = productId;
    document.getElementById('reportProductLabel').textContent = `Product: ${name}`;
    document.getElementById('reportExpectedLoc').value = loc || 'Not assigned';
    document.getElementById('reportDesc').value = '';
    new bootstrap.Modal(document.getElementById('reportModal')).show();
}

async function handleReportSubmit(e) {
    e.preventDefault();
    try {
        await PM.api('/api/reports', {
            method: 'POST',
            body: {
                productId: Number(document.getElementById('reportProductId').value),
                reportType: document.getElementById('reportType').value,
                expectedLocation: document.getElementById('reportExpectedLoc').value,
                description: document.getElementById('reportDesc').value.trim()
            }
        });
        bootstrap.Modal.getInstance(document.getElementById('reportModal')).hide();
        PM.toast('Report submitted! Our store staff will inspect the shelf.', 'success');
    } catch (err) { PM.toast(err.message, 'danger'); }
}

async function openCustomerPanel(tab = 'orders') {
    if (!currentUser) {
        openAuthModal('login');
        return;
    }
    new bootstrap.Modal(document.getElementById('customerPanelModal')).show();
    await switchCustomerTab(tab);
}

async function switchCustomerTab(tab) {
    document.querySelectorAll('#cpTabs .nav-link').forEach(btn => btn.classList.toggle('active', btn.dataset.tab === tab));
    const el = document.getElementById('cpContent');
    el.innerHTML = `<div class="text-center py-4"><div class="spinner-border spinner-border-sm"></div></div>`;

    try {
        if (tab === 'orders') {
            const orders = await PM.api('/api/customer/orders');
            el.innerHTML = orders.length ? orders.map(o => `
                <div class="card border rounded-3 mb-2">
                    <div class="card-body py-2 px-3">
                        <div class="d-flex justify-content-between align-items-center">
                            <div>
                                <strong>#${PM.escapeHtml(o.invoiceNumber)}</strong>
                                <span class="badge ${o.paymentStatus === 'SUCCESS' ? 'bg-success' : o.paymentStatus === 'FAILED' ? 'bg-danger' : 'bg-warning text-dark'} ms-2">${PM.escapeHtml(o.paymentStatus)}</span>
                            </div>
                            <strong class="text-success">${PM.formatINR(o.totalAmount)}</strong>
                        </div>
                        <div class="small text-muted">${new Date(o.createdAt).toLocaleString()} • ${o.items.length} item(s) • ${PM.escapeHtml(o.paymentMethod)}</div>
                    </div>
                </div>`).join('') : `<p class="text-muted text-center py-4">No orders placed yet.</p>`;
        } else if (tab === 'wishlist') {
            const wl = await PM.api('/api/wishlist');
            el.innerHTML = wl.length ? `<div class="row g-2">${wl.map(p => `
                <div class="col-md-6">
                    <div class="d-flex gap-2 align-items-center border rounded-3 p-2">
                        <img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" width="48" height="48" onerror="PM.productImgFallback(this)">
                        <div class="flex-grow-1 min-w-0">
                            <div class="fw-semibold small text-truncate">${PM.escapeHtml(p.name)}</div>
                            <div class="small text-success fw-bold">${PM.formatINR(p.discountedPrice)}</div>
                        </div>
                        <button class="btn btn-sm pm-btn-primary" onclick="addToCart(${p.id}, 1)">Add</button>
                    </div>
                </div>`).join('')}</div>` : `<p class="text-muted text-center py-4">Your wishlist is empty.</p>`;
        } else if (tab === 'lists') {
            const lists = await PM.api('/api/shopping-lists');
            el.innerHTML = `
                <form class="input-group mb-3" onsubmit="createShoppingList(event)">
                    <input type="text" class="form-control" id="newListName" placeholder="New shopping list name (e.g. Monthly Groceries)" required>
                    <button class="btn pm-btn-primary" type="submit">Create List</button>
                </form>
                ${lists.length ? lists.map(l => `
                    <div class="card border rounded-3 mb-2">
                        <div class="card-header bg-light d-flex justify-content-between align-items-center py-2">
                            <strong>${PM.escapeHtml(l.name)}</strong>
                            <span class="badge bg-success-subtle text-success-emphasis">Est. ${PM.formatINR(l.estimatedTotal)}</span>
                        </div>
                        <div class="card-body py-2">
                            ${l.items.length ? l.items.map(i => `
                                <div class="d-flex justify-content-between align-items-center small py-1 border-bottom">
                                    <label class="form-check-label">
                                        <input type="checkbox" class="form-check-input me-2" ${i.purchased ? 'checked' : ''} onchange="toggleListItem(${l.id}, ${i.id}, this.checked)">
                                        <span class="${i.purchased ? 'text-decoration-line-through text-muted' : ''}">${PM.escapeHtml(i.productName)} (×${i.quantity})</span>
                                    </label>
                                    <span>${PM.formatINR(i.lineTotal)}</span>
                                </div>`).join('') : `<div class="small text-muted">No items added yet.</div>`}
                        </div>
                    </div>`).join('') : `<p class="text-muted text-center py-3">Create a smart shopping list to plan your trip.</p>`}`;
        } else if (tab === 'profile') {
            el.innerHTML = `
                <form onsubmit="updateProfile(event)">
                    <div class="row g-2">
                        <div class="col-md-6"><label class="form-label small fw-semibold">Full Name</label><input class="form-control" id="pfName" value="${PM.escapeHtml(currentUser.fullName)}" required></div>
                        <div class="col-md-6"><label class="form-label small fw-semibold">Phone</label><input class="form-control" id="pfPhone" value="${PM.escapeHtml(currentUser.phone || '')}"></div>
                        <div class="col-12"><label class="form-label small fw-semibold">Address</label><input class="form-control" id="pfAddress" value="${PM.escapeHtml(currentUser.address || '')}"></div>
                        <div class="col-md-6"><label class="form-label small fw-semibold">City</label><input class="form-control" id="pfCity" value="${PM.escapeHtml(currentUser.city || '')}"></div>
                        <div class="col-md-6"><label class="form-label small fw-semibold">Pincode</label><input class="form-control" id="pfPincode" value="${PM.escapeHtml(currentUser.pincode || '')}"></div>
                    </div>
                    <div class="mt-3 d-flex justify-content-between align-items-center">
                        <span class="badge bg-warning-subtle text-warning-emphasis px-3 py-2">Loyalty Points: ${currentUser.loyaltyPoints || 0}</span>
                        <button type="submit" class="btn pm-btn-primary">Save Profile</button>
                    </div>
                </form>`;
        }
    } catch (e) { el.innerHTML = `<div class="alert alert-danger">${PM.escapeHtml(e.message)}</div>`; }
}

async function createShoppingList(e) {
    e.preventDefault();
    const name = document.getElementById('newListName').value.trim();
    if (!name) return;
    await PM.api('/api/shopping-lists', { method: 'POST', body: { name } });
    PM.toast('Shopping list created!', 'success');
    switchCustomerTab('lists');
}

async function toggleListItem(listId, itemId, purchased) {
    await PM.api(`/api/shopping-lists/${listId}/items/${itemId}?purchased=${purchased}`, { method: 'PATCH' });
    switchCustomerTab('lists');
}

async function updateProfile(e) {
    e.preventDefault();
    currentUser = await PM.api('/api/customer/profile', {
        method: 'PUT',
        body: {
            fullName: document.getElementById('pfName').value.trim(),
            phone: document.getElementById('pfPhone').value.trim(),
            address: document.getElementById('pfAddress').value.trim(),
            city: document.getElementById('pfCity').value.trim(),
            pincode: document.getElementById('pfPincode').value.trim()
        }
    });
    updateAccountMenu();
    PM.toast('Profile updated!', 'success');
}

function renderFeatured(list) {
    const sec = document.getElementById('featuredSection');
    const grid = document.getElementById('featuredGrid');
    if (!sec || !grid) return;
    const picks = list.filter(p => p.currentStock > 0 && (p.imageUrl || '').endsWith('.jpg')).slice(0, 4);
    if (!picks.length) { sec.classList.add('d-none'); return; }
    sec.classList.remove('d-none');
    grid.innerHTML = picks.map(p => `
        <div class="col-6 col-lg-3">
            <div class="card border-0 shadow-sm rounded-4 h-100 p-2 text-center" style="cursor:pointer" onclick="viewProductDetails(${p.id})">
                <div class="bg-white rounded-3 p-2 mb-2 d-flex align-items-center justify-content-center" style="height:125px;">
                    <img src="${PM.escapeHtml(p.imageUrl)}" alt="${PM.escapeHtml(p.name)}" data-category="${PM.escapeHtml(p.categoryName || '')}" style="max-height:110px;max-width:100%;object-fit:contain;" onerror="PM.productImgFallback(this)">
                </div>
                <div class="small fw-bold text-truncate px-1">${PM.escapeHtml(p.name)}</div>
                <div class="small text-muted">${PM.escapeHtml(p.brand)} • ${PM.escapeHtml(p.unit || 'unit')}</div>
                <div class="fw-bold text-success mt-1">${PM.formatINR(p.discountedPrice)}</div>
            </div>
        </div>`).join('');
}

function renderRecentlyViewed() {
    let ids = [];
    try { ids = JSON.parse(localStorage.getItem('primemart_guest_recent') || '[]'); } catch { ids = []; }
    const recent = ids.map(id => allProducts.find(p => p.id === id)).filter(Boolean).slice(0, 4);
    const sec = document.getElementById('recentSection');
    if (!recent.length) { sec.classList.add('d-none'); return; }
    sec.classList.remove('d-none');
    document.getElementById('recentGrid').innerHTML = recent.map(p => `
        <div class="col-6 col-md-3">
            <div class="card border-0 shadow-sm rounded-3 p-2 d-flex flex-row align-items-center gap-2" style="cursor:pointer" onclick="viewProductDetails(${p.id})">
                <img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" width="48" height="48" onerror="PM.productImgFallback(this)">
                <div class="min-w-0">
                    <div class="small fw-semibold text-truncate">${PM.escapeHtml(p.name)}</div>
                    <div class="small text-success fw-bold">${PM.formatINR(p.discountedPrice)}</div>
                </div>
            </div>
        </div>`).join('');
}
