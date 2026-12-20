// PrimeMart Staff Operations Dashboard Logic
let staffProducts = [];
let staffCustomersCache = [];
let staffSalesCache = [];

document.addEventListener('DOMContentLoaded', async () => {
    document.getElementById('staffLoginForm').addEventListener('submit', handleStaffLogin);
    document.querySelectorAll('#staffNav .nav-link').forEach(link => {
        link.addEventListener('click', () => {
            document.querySelectorAll('#staffNav .nav-link').forEach(l => l.classList.remove('active'));
            link.classList.add('active');
            loadStaffSection(link.dataset.section);
        });
    });

    try {
        const me = await PM.api('/api/auth/me');
        if (me.roles && (me.roles.includes('STAFF') || me.roles.includes('ADMIN'))) {
            showStaffApp(me);
        }
    } catch { /* stay on login */ }
});

async function handleStaffLogin(e) {
    e.preventDefault();
    try {
        const me = await PM.api('/api/auth/login', {
            method: 'POST',
            body: {
                email: document.getElementById('staffEmail').value.trim(),
                password: document.getElementById('staffPassword').value
            }
        });
        if (!me.roles || (!me.roles.includes('STAFF') && !me.roles.includes('ADMIN'))) {
            await PM.api('/api/auth/logout', { method: 'POST' });
            PM.toast('Access denied: Staff role required.', 'danger');
            return;
        }
        showStaffApp(me);
    } catch (err) { PM.toast(err.message, 'danger'); }
}

function showStaffApp(user) {
    document.getElementById('staffLoginView').classList.add('d-none');
    document.getElementById('staffAppView').classList.remove('d-none');
    document.getElementById('staffUserLabel').textContent = user.email;
    loadStaffSection('dashboard');
}

async function staffLogout() {
    await PM.api('/api/auth/logout', { method: 'POST' });
    location.reload();
}

async function loadStaffSection(section) {
    const content = document.getElementById('staffContent');
    content.innerHTML = `<div class="text-center py-5"><div class="spinner-border text-success"></div></div>`;
    const titles = {
        dashboard: 'Staff Operations Dashboard', products: 'Product Lookup', customers: 'Customers',
        newsale: 'New In-Store Sale', sales: 'Sales History', inventory: 'Inventory Updates',
        shelf: 'Shelf Availability', reports: 'Missing Product Reports', replenish: 'Replenishment Requests'
    };
    document.getElementById('staffPageTitle').textContent = titles[section] || 'Staff';

    try {
        if (section === 'dashboard') await renderStaffDashboard();
        else if (section === 'products') await renderStaffProducts();
        else if (section === 'customers') await renderStaffCustomers();
        else if (section === 'newsale') await renderNewSale();
        else if (section === 'sales') await renderStaffSales();
        else if (section === 'inventory') await renderStaffInventory();
        else if (section === 'shelf') await renderShelfAvailability();
        else if (section === 'reports') await renderStaffReports();
        else if (section === 'replenish') await renderReplenish();
    } catch (e) {
        content.innerHTML = `<div class="alert alert-danger">${PM.escapeHtml(e.message)}</div>`;
    }
}

async function renderStaffDashboard() {
    const d = await PM.api('/api/staff/dashboard');
    document.getElementById('staffContent').innerHTML = `
        <div class="row g-3 mb-4">
            <div class="col-6 col-md-3"><div class="pm-kpi-card"><div class="small text-muted fw-semibold">Today's Sales</div><div class="fs-3 fw-bold text-primary">${d.todaySales}</div></div></div>
            <div class="col-6 col-md-3"><div class="pm-kpi-card"><div class="small text-muted fw-semibold">Today's Revenue</div><div class="fs-3 fw-bold text-success">${PM.formatINR(d.todayRevenue)}</div></div></div>
            <div class="col-6 col-md-3"><div class="pm-kpi-card"><div class="small text-muted fw-semibold">Available Products</div><div class="fs-3 fw-bold">${d.availableProducts}</div></div></div>
            <div class="col-6 col-md-3"><div class="pm-kpi-card"><div class="small text-muted fw-semibold">Low Stock Items</div><div class="fs-3 fw-bold text-danger">${d.lowStockCount}</div></div></div>
        </div>
        <div class="pm-table-card p-3 mb-3">
            <h6 class="fw-bold mb-2">Low Stock Priority Items</h6>
            <div class="table-responsive"><table class="table table-sm mb-0"><thead class="table-light"><tr><th>SKU</th><th>Product</th><th>Stock</th><th>Min</th><th>Location</th></tr></thead>
            <tbody>${d.lowStockProducts.map(p => `<tr><td>${PM.escapeHtml(p.sku)}</td><td class="fw-semibold">${PM.escapeHtml(p.name)}</td><td class="text-danger fw-bold">${p.currentStock}</td><td>${p.minStock}</td><td class="small">${p.location ? PM.escapeHtml(p.location.formattedLocation) : '-'}</td></tr>`).join('')}</tbody></table></div>
        </div>`;
}

async function renderStaffProducts() {
    staffProducts = await PM.api('/api/staff/products');
    document.getElementById('staffContent').innerHTML = `
        <div class="pm-table-card"><div class="table-responsive"><table class="table table-hover align-middle mb-0"><thead class="table-light"><tr><th>SKU</th><th>Product</th><th>Price</th><th>Stock</th><th>Shelf</th><th>Location</th></tr></thead>
        <tbody>${staffProducts.map(p => `<tr><td class="small text-muted">${PM.escapeHtml(p.sku)}</td><td><div class="d-flex align-items-center gap-2"><img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" alt="${PM.escapeHtml(p.name)}" width="46" height="36" class="rounded-2 border bg-light p-1 flex-shrink-0" style="object-fit:contain" onerror="PM.productImgFallback(this)"><div><div class="fw-semibold">${PM.escapeHtml(p.name)}</div><small class="text-muted">${PM.escapeHtml(p.brand)} • ${PM.escapeHtml(p.unit || 'unit')}</small></div></div></td><td>${PM.formatINR(p.sellingPrice)}</td><td><span class="badge ${p.lowStock ? 'bg-danger' : 'bg-success'}">${p.currentStock}</span></td>
        <td><span class="badge ${p.shelfAvailable ? 'bg-success' : 'bg-danger'}">${p.shelfAvailable ? 'On Shelf' : 'Unavailable'}</span></td>
        <td class="small">${p.location ? PM.escapeHtml(p.location.aisleCode + ' • ' + p.location.shelfCode) : '-'}</td></tr>`).join('')}</tbody></table></div></div>`;
}

async function renderStaffCustomers() {
    staffCustomersCache = await PM.api('/api/staff/customers');
    document.getElementById('staffContent').innerHTML = `
        <div class="card border-0 shadow-sm rounded-4 p-3 mb-3">
            <div class="row g-2 align-items-center">
                <div class="col-md-5"><input type="search" class="form-control form-control-sm" id="staffCustSearch" placeholder="Search by customer name or email..." oninput="filterStaffCustomers()"></div>
                <div class="col-md-7 text-md-end small text-muted"><strong id="staffCustCount">${staffCustomersCache.length}</strong> customer record(s)</div>
            </div>
        </div>
        <div class="pm-table-card"><div class="table-responsive"><table class="table table-hover align-middle mb-0">
            <thead class="table-light"><tr><th>ID</th><th>Customer Name</th><th>Email</th><th>Phone</th><th>Registered</th><th>Orders</th><th>Total Purchased</th><th>Status</th><th>Action</th></tr></thead>
            <tbody id="staffCustBody"></tbody>
        </table></div></div>`;
    filterStaffCustomers();
}

function filterStaffCustomers() {
    const q = (document.getElementById('staffCustSearch')?.value || '').trim().toLowerCase();
    const list = staffCustomersCache.filter(c => !q || (c.fullName || '').toLowerCase().includes(q) || (c.email || '').toLowerCase().includes(q));
    const countEl = document.getElementById('staffCustCount');
    if (countEl) countEl.textContent = list.length;
    const body = document.getElementById('staffCustBody');
    if (!body) return;
    body.innerHTML = list.length ? list.map(c => `
        <tr>
            <td class="small text-muted">#${c.customerId}</td>
            <td><strong>${PM.escapeHtml(c.fullName)}</strong><div class="small text-muted">${PM.escapeHtml(c.city || '')}</div></td>
            <td class="small">${PM.escapeHtml(c.email)}</td>
            <td class="small">${PM.escapeHtml(c.phone || '-')}</td>
            <td class="small">${c.registrationDate ? new Date(c.registrationDate).toLocaleDateString() : '-'}</td>
            <td><span class="badge bg-light text-dark border">${c.totalOrders || 0}</span></td>
            <td class="fw-bold text-success">${PM.formatINR(c.totalSpent)}</td>
            <td><span class="badge ${c.active ? 'bg-success' : 'bg-secondary'}">${c.active ? 'Active' : 'Sample Profile'}</span></td>
            <td><button class="btn btn-sm btn-outline-primary" onclick="viewStaffCustomerOrders(${c.id}, '${PM.escapeHtml(c.fullName)}')">History</button></td>
        </tr>`).join('') : `<tr><td colspan="9" class="text-center text-muted py-4">No matching customers found.</td></tr>`;
}

async function viewStaffCustomerOrders(userId, name) {
    const orders = await PM.api(`/api/staff/customers/${userId}/orders`);
    document.getElementById('staffModalTitle').textContent = `Purchase History – ${name}`;
    document.getElementById('staffModalBody').innerHTML = orders.length ? orders.map(o => `
        <div class="card border rounded-3 mb-2"><div class="card-body py-2 px-3">
            <div class="d-flex justify-content-between align-items-center">
                <div><strong>${PM.escapeHtml(o.invoiceNumber)}</strong> <span class="badge bg-light text-dark border ms-1">${PM.escapeHtml(o.saleChannel)}</span> <span class="badge ${o.paymentStatus === 'SUCCESS' ? 'bg-success' : 'bg-danger'} ms-1">${PM.escapeHtml(o.paymentStatus)}</span></div>
                <strong class="text-success">${PM.formatINR(o.totalAmount)}</strong>
            </div>
            <div class="small text-muted">${new Date(o.createdAt).toLocaleString()} • ${o.items.length} item(s) • ${PM.escapeHtml(o.orderStatus)}</div>
        </div></div>`).join('') : `<p class="text-muted text-center py-4">No purchase records for this customer yet.</p>`;
    new bootstrap.Modal(document.getElementById('staffModal')).show();
}

async function renderNewSale() {
    staffProducts = await PM.api('/api/staff/products');
    document.getElementById('staffContent').innerHTML = `
        <div class="card border-0 shadow-sm rounded-4 p-4" style="max-width:640px;">
            <h5 class="fw-bold mb-3">Record Walk-In Store Sale</h5>
            <form id="newSaleForm">
                <div class="mb-3"><label class="form-label small fw-semibold">Product</label>
                    <select class="form-select" id="nsProd">${staffProducts.filter(p => p.currentStock > 0).map(p => `<option value="${p.id}">${PM.escapeHtml(p.name)} — ${PM.formatINR(p.discountedPrice)} (Stock: ${p.currentStock})</option>`).join('')}</select></div>
                <div class="row g-2 mb-3">
                    <div class="col-md-6"><label class="form-label small fw-semibold">Quantity</label><input type="number" class="form-control" id="nsQty" value="1" min="1" required></div>
                    <div class="col-md-6"><label class="form-label small fw-semibold">Payment Method</label>
                        <select class="form-select" id="nsMethod"><option value="CASH">Cash</option><option value="UPI">UPI</option><option value="CARD">Card</option></select></div>
                </div>
                <button class="btn pm-btn-primary px-4" type="submit">Complete Sale &amp; Generate Invoice</button>
            </form>
            <div id="nsResult" class="mt-3"></div>
        </div>`;
    document.getElementById('newSaleForm').onsubmit = async e => {
        e.preventDefault();
        try {
            const sale = await PM.api('/api/staff/sales', {
                method: 'POST',
                body: {
                    paymentMethod: nsMethod.value,
                    items: [{ productId: Number(nsProd.value), quantity: Number(nsQty.value) }]
                }
            });
            document.getElementById('nsResult').innerHTML = `<div class="alert alert-success mb-0">Sale confirmed! Invoice <strong>#${PM.escapeHtml(sale.invoiceNumber)}</strong> • Total <strong>${PM.formatINR(sale.totalAmount)}</strong>. Stock deducted.</div>`;
            PM.toast('In-store sale recorded!', 'success');
        } catch (err) { PM.toast(err.message, 'danger'); }
    };
}

async function renderStaffSales() {
    staffSalesCache = await PM.api('/api/staff/sales');
    document.getElementById('staffContent').innerHTML = `
        <div class="card border-0 shadow-sm rounded-4 p-3 mb-3">
            <div class="row g-2 align-items-end">
                <div class="col-md-4"><label class="form-label small fw-semibold mb-1">Search Invoice</label><input type="search" class="form-control form-control-sm" id="stSaleSearch" placeholder="e.g. PM-HIST-1001" oninput="filterStaffSales()"></div>
                <div class="col-md-3"><label class="form-label small fw-semibold mb-1">Payment Status</label><select class="form-select form-select-sm" id="stSaleStatus" onchange="filterStaffSales()"><option value="">All</option><option value="SUCCESS">SUCCESS</option><option value="FAILED">FAILED</option><option value="PENDING">PENDING</option></select></div>
                <div class="col-md-3"><label class="form-label small fw-semibold mb-1">Date</label><input type="date" class="form-control form-control-sm" id="stSaleDate" onchange="filterStaffSales()"></div>
                <div class="col-md-2"><button class="btn btn-sm btn-outline-secondary w-100" onclick="stSaleSearch.value='';stSaleStatus.value='';stSaleDate.value='';filterStaffSales()">Reset</button></div>
            </div>
        </div>
        <div class="pm-table-card"><div class="table-responsive"><table class="table table-hover align-middle mb-0">
            <thead class="table-light"><tr><th>Invoice</th><th>Channel</th><th>Customer</th><th>Total</th><th>Payment</th><th>Order</th><th>Date &amp; Time</th><th>Details</th></tr></thead>
            <tbody id="stSalesBody"></tbody>
        </table></div></div>`;
    filterStaffSales();
}

function filterStaffSales() {
    const q = (document.getElementById('stSaleSearch')?.value || '').trim().toLowerCase();
    const st = document.getElementById('stSaleStatus')?.value || '';
    const dt = document.getElementById('stSaleDate')?.value || '';
    const list = staffSalesCache.filter(s =>
        (!q || (s.invoiceNumber || '').toLowerCase().includes(q) || (s.customerName || '').toLowerCase().includes(q)) &&
        (!st || s.paymentStatus === st) &&
        (!dt || (s.createdAt || '').startsWith(dt))
    );
    const body = document.getElementById('stSalesBody');
    if (!body) return;
    body.innerHTML = list.length ? list.map(s => `
        <tr>
            <td class="fw-semibold">${PM.escapeHtml(s.invoiceNumber)}</td>
            <td><span class="badge bg-light text-dark border">${PM.escapeHtml(s.saleChannel)}</span></td>
            <td>${PM.escapeHtml(s.customerName)}</td>
            <td class="fw-bold text-success">${PM.formatINR(s.totalAmount)}</td>
            <td><span class="badge ${s.paymentStatus === 'SUCCESS' ? 'bg-success' : s.paymentStatus === 'FAILED' ? 'bg-danger' : 'bg-warning text-dark'}">${PM.escapeHtml(s.paymentStatus)}</span></td>
            <td><span class="badge bg-secondary-subtle text-secondary-emphasis">${PM.escapeHtml(s.orderStatus)}</span></td>
            <td class="small">${new Date(s.createdAt).toLocaleString()}</td>
            <td><button class="btn btn-sm btn-outline-primary" onclick="viewStaffInvoice(${s.id})">Invoice</button></td>
        </tr>`).join('') : `<tr><td colspan="8" class="text-center text-muted py-4">No sales match your filter.</td></tr>`;
}

async function viewStaffInvoice(saleId) {
    const s = await PM.api(`/api/staff/sales/${saleId}`);
    document.getElementById('staffModalTitle').textContent = `Invoice #${s.invoiceNumber}`;
    document.getElementById('staffModalBody').innerHTML = `
        <div class="row g-2 small mb-3">
            <div class="col-md-6"><strong>Customer:</strong> ${PM.escapeHtml(s.customerName)}</div>
            <div class="col-md-6"><strong>Channel:</strong> ${PM.escapeHtml(s.saleChannel)} • <strong>Method:</strong> ${PM.escapeHtml(s.paymentMethod)}</div>
            <div class="col-md-6"><strong>Date:</strong> ${new Date(s.createdAt).toLocaleString()}</div>
            <div class="col-md-6"><strong>Payment:</strong> <span class="badge ${s.paymentStatus === 'SUCCESS' ? 'bg-success' : 'bg-danger'}">${PM.escapeHtml(s.paymentStatus)}</span> • <strong>Order:</strong> ${PM.escapeHtml(s.orderStatus)}</div>
        </div>
        <table class="table table-sm"><thead class="table-light"><tr><th>Product</th><th>SKU</th><th>Qty</th><th>Unit Price</th><th>Line Total</th></tr></thead>
        <tbody>${s.items.map(i => `<tr><td>${PM.escapeHtml(i.productName)}</td><td class="small text-muted">${PM.escapeHtml(i.sku)}</td><td>${i.quantity}</td><td>${PM.formatINR(i.unitPrice)}</td><td class="fw-semibold">${PM.formatINR(i.lineTotal)}</td></tr>`).join('')}</tbody></table>
        <div class="text-end small">
            <div>Subtotal: <strong>${PM.formatINR(s.subtotal)}</strong></div>
            <div>Discount: <strong class="text-success">-${PM.formatINR(s.discountTotal)}</strong></div>
            <div>GST (5%): <strong>${PM.formatINR(s.taxTotal)}</strong></div>
            <div class="fs-5 mt-1">Total: <strong class="text-success">${PM.formatINR(s.totalAmount)}</strong></div>
        </div>`;
    new bootstrap.Modal(document.getElementById('staffModal')).show();
}

async function renderStaffInventory() {
    const prods = await PM.api('/api/staff/products');
    document.getElementById('staffContent').innerHTML = `
        <div class="pm-table-card"><div class="table-responsive"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>SKU</th><th>Product</th><th>Current Stock</th><th>Update Stock</th></tr></thead>
        <tbody>${prods.map(p => `<tr><td class="small text-muted">${PM.escapeHtml(p.sku)}</td><td><div class="d-flex align-items-center gap-2"><img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" width="42" height="32" class="rounded border bg-light p-1" style="object-fit:contain" onerror="PM.productImgFallback(this)"><span class="fw-semibold">${PM.escapeHtml(p.name)}</span></div></td><td><span class="badge ${p.lowStock ? 'bg-danger' : 'bg-success'}">${p.currentStock}</span></td>
        <td><div class="btn-group btn-group-sm"><button class="btn btn-outline-success" onclick="adjustStock(${p.id}, 10, 'RESTOCK')">+10</button><button class="btn btn-outline-danger" onclick="adjustStock(${p.id}, -1, 'ADJUSTMENT')">-1</button></div></td></tr>`).join('')}</tbody></table></div></div>`;
}

async function adjustStock(id, change, type) {
    try {
        await PM.api(`/api/staff/inventory/${id}/stock`, { method: 'PUT', body: { quantityChange: change, transactionType: type, notes: 'Staff physical stock check update' } });
        PM.toast('Stock updated!', 'success');
        renderStaffInventory();
    } catch (e) { PM.toast(e.message, 'danger'); }
}

async function renderShelfAvailability() {
    const prods = await PM.api('/api/staff/products');
    document.getElementById('staffContent').innerHTML = `
        <div class="pm-table-card"><div class="table-responsive"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>Product</th><th>Location</th><th>Recorded Stock</th><th>Shelf Status</th><th>Toggle</th></tr></thead>
        <tbody>${prods.map(p => `<tr><td><div class="d-flex align-items-center gap-2"><img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" width="40" height="30" class="rounded border bg-light p-1" style="object-fit:contain" onerror="PM.productImgFallback(this)"><span class="fw-semibold">${PM.escapeHtml(p.name)}</span></div></td><td class="small">${p.location ? PM.escapeHtml(p.location.formattedLocation) : '-'}</td><td>${p.currentStock}</td>
        <td><span class="badge ${p.shelfAvailable ? 'bg-success' : 'bg-danger'}">${p.shelfAvailable ? 'Available on Shelf' : 'Empty / Unavailable'}</span></td>
        <td><button class="btn btn-sm ${p.shelfAvailable ? 'btn-outline-danger' : 'btn-outline-success'}" onclick="toggleShelf(${p.id}, ${!p.shelfAvailable})">${p.shelfAvailable ? 'Mark Empty' : 'Mark On Shelf'}</button></td></tr>`).join('')}</tbody></table></div></div>`;
}

async function toggleShelf(productId, available) {
    await PM.api(`/api/staff/inventory/${productId}/shelf`, { method: 'PUT', body: { shelfAvailable: available, shelfStatus: available ? 'IN_STOCK' : 'OUT_OF_STOCK', notes: 'Manual shelf check' } });
    PM.toast('Shelf availability updated!', 'success');
    renderShelfAvailability();
}

async function renderStaffReports() {
    const reps = await PM.api('/api/staff/reports');
    document.getElementById('staffContent').innerHTML = `
        <div class="pm-table-card"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>Product</th><th>Type</th><th>Description</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>${reps.map(r => `<tr><td class="fw-semibold">${PM.escapeHtml(r.productName)}</td><td><span class="badge bg-warning-subtle text-warning-emphasis">${PM.escapeHtml(r.reportType)}</span></td><td class="small">${PM.escapeHtml(r.description)}</td><td><span class="badge bg-secondary">${PM.escapeHtml(r.status)}</span></td>
        <td><button class="btn btn-sm btn-outline-success" onclick="staffResolveReport(${r.id})">Mark Resolved</button></td></tr>`).join('')}</tbody></table></div>`;
}

async function staffResolveReport(id) {
    await PM.api(`/api/staff/reports/${id}`, { method: 'PATCH', body: { status: 'RESOLVED', notes: 'Restocked and checked on shelf by staff' } });
    PM.toast('Report resolved!', 'success');
    renderStaffReports();
}

async function renderReplenish() {
    const [reqs, prods] = await Promise.all([PM.api('/api/staff/replenishment'), PM.api('/api/staff/products')]);
    document.getElementById('staffContent').innerHTML = `
        <div class="card border-0 shadow-sm rounded-4 p-3 mb-3">
            <h6 class="fw-bold mb-2">Submit Replenishment Request</h6>
            <form id="repForm" class="row g-2 align-items-end">
                <div class="col-md-5"><select class="form-select form-select-sm" id="rpProd">${prods.map(p => `<option value="${p.id}">${PM.escapeHtml(p.name)} (Stock: ${p.currentStock})</option>`).join('')}</select></div>
                <div class="col-md-2"><input type="number" class="form-control form-control-sm" id="rpQty" value="25" min="1" placeholder="Qty"></div>
                <div class="col-md-2"><select class="form-select form-select-sm" id="rpPrio"><option value="LOW">LOW</option><option value="MEDIUM" selected>MEDIUM</option><option value="HIGH">HIGH</option><option value="URGENT">URGENT</option></select></div>
                <div class="col-md-3"><button class="btn btn-sm pm-btn-primary w-100" type="submit">Submit Request</button></div>
            </form>
        </div>
        <div class="pm-table-card"><table class="table mb-0"><thead class="table-light"><tr><th>Product</th><th>Qty</th><th>Priority</th><th>Status</th><th>Date</th></tr></thead>
        <tbody>${reqs.map(r => `<tr><td class="fw-semibold">${PM.escapeHtml(r.productName)}</td><td>${r.requestedQuantity}</td><td><span class="badge bg-warning-subtle text-warning-emphasis">${PM.escapeHtml(r.priority)}</span></td><td>${PM.escapeHtml(r.status)}</td><td class="small">${new Date(r.createdAt).toLocaleDateString()}</td></tr>`).join('')}</tbody></table></div>`;
    document.getElementById('repForm').onsubmit = async e => {
        e.preventDefault();
        await PM.api('/api/staff/replenishment', { method: 'POST', body: { productId: Number(rpProd.value), requestedQuantity: Number(rpQty.value), priority: rpPrio.value, notes: 'Requested from staff dashboard' } });
        PM.toast('Replenishment request submitted!', 'success');
        renderReplenish();
    };
}
