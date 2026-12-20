// PrimeMart Admin Dashboard Logic
let adminCharts = [];
let adminCategories = [], adminSuppliers = [], adminLocations = [], adminProducts = [];
let adminCustomersCache = [], adminStaffCache = [], adminSalesCache = [];

document.addEventListener('DOMContentLoaded', async () => {
    document.getElementById('adminLoginForm').addEventListener('submit', handleAdminLogin);
    const setupForm = document.getElementById('adminSetupForm');
    if (setupForm) setupForm.addEventListener('submit', handleAdminSetup);

    document.querySelectorAll('#adminNav .nav-link').forEach(link => {
        link.addEventListener('click', () => {
            document.querySelectorAll('#adminNav .nav-link').forEach(l => l.classList.remove('active'));
            link.classList.add('active');
            loadAdminSection(link.dataset.section);
        });
    });

    try {
        const status = await PM.api('/api/auth/setup-status');
        if (status && status.adminSetupRequired) {
            document.getElementById('adminLoginView').classList.add('d-none');
            document.getElementById('adminSetupView').classList.remove('d-none');
            return;
        }
    } catch { /* fall through to session check */ }

    try {
        const me = await PM.api('/api/auth/me');
        if (me.roles && me.roles.includes('ADMIN')) {
            showAdminApp(me);
        }
    } catch { /* stay on login */ }
});

function toggleSetupPassword() {
    const input = document.getElementById('setupAdminPassword');
    const icon = document.getElementById('toggleSetupPasswordIcon');
    if (input.type === 'password') {
        input.type = 'text';
        icon.className = 'bi bi-eye-slash';
    } else {
        input.type = 'password';
        icon.className = 'bi bi-eye';
    }
}

async function handleAdminSetup(e) {
    e.preventDefault();
    try {
        const me = await PM.api('/api/auth/setup-admin', {
            method: 'POST',
            body: {
                fullName: document.getElementById('setupAdminName').value.trim(),
                email: document.getElementById('setupAdminEmail').value.trim(),
                password: document.getElementById('setupAdminPassword').value
            }
        });
        document.getElementById('adminSetupView').classList.add('d-none');
        PM.toast('Initial Admin account created successfully!', 'success');
        showAdminApp(me);
    } catch (err) {
        PM.toast(err.message, 'danger');
    }
}

async function handleAdminLogin(e) {
    e.preventDefault();
    try {
        const me = await PM.api('/api/auth/login', {
            method: 'POST',
            body: {
                email: document.getElementById('adminEmail').value.trim(),
                password: document.getElementById('adminPassword').value
            }
        });
        if (!me.roles || !me.roles.includes('ADMIN')) {
            await PM.api('/api/auth/logout', { method: 'POST' });
            PM.toast('Access denied: Admin role required.', 'danger');
            return;
        }
        showAdminApp(me);
    } catch (err) {
        PM.toast(err.message, 'danger');
    }
}

function showAdminApp(user) {
    document.getElementById('adminLoginView').classList.add('d-none');
    document.getElementById('adminAppView').classList.remove('d-none');
    document.getElementById('adminUserLabel').textContent = user.email;
    loadAdminSection('dashboard');
}

async function adminLogout() {
    await PM.api('/api/auth/logout', { method: 'POST' });
    location.reload();
}

function destroyCharts() {
    adminCharts.forEach(c => c.destroy());
    adminCharts = [];
}

async function loadAdminSection(section) {
    destroyCharts();
    const content = document.getElementById('adminContent');
    content.innerHTML = `<div class="text-center py-5"><div class="spinner-border text-success"></div></div>`;
    const titles = {
        dashboard: 'Dashboard Overview', products: 'Products Management', categories: 'Categories',
        suppliers: 'Suppliers', customers: 'Customers', staff: 'Staff Management',
        inventory: 'Inventory & Stock Control', sales: 'Sales History', offers: 'Offers & Discounts',
        locations: 'Store Locations', reports: 'Product & Shelf Reports', audit: 'System Audit Logs'
    };
    document.getElementById('adminPageTitle').textContent = titles[section] || 'Admin';

    try {
        if (section === 'dashboard') await renderDashboard();
        else if (section === 'products') await renderProducts();
        else if (section === 'categories') await renderCategories();
        else if (section === 'suppliers') await renderSuppliers();
        else if (section === 'customers') await renderCustomers();
        else if (section === 'staff') await renderStaff();
        else if (section === 'inventory') await renderInventory();
        else if (section === 'sales') await renderSales();
        else if (section === 'offers') await renderOffers();
        else if (section === 'locations') await renderLocations();
        else if (section === 'reports') await renderReports();
        else if (section === 'audit') await renderAudit();
    } catch (e) {
        content.innerHTML = `<div class="alert alert-danger">${PM.escapeHtml(e.message)}</div>`;
    }
}

async function renderDashboard() {
    const d = await PM.api('/api/admin/dashboard');
    document.getElementById('adminContent').innerHTML = `
        <div class="row g-3 mb-4">
            ${kpiCard('Total Products', d.totalProducts, 'bi-box-seam', '#EFF6FF', '#1D4ED8')}
            ${kpiCard('Total Customers', d.totalCustomers, 'bi-people', '#F0FDF4', '#16A34A')}
            ${kpiCard('Total Staff', d.totalStaff, 'bi-person-badge', '#FFF7ED', '#EA580C')}
            ${kpiCard('Total Sales', d.totalSales, 'bi-bag-check', '#F5F3FF', '#7C3AED')}
            ${kpiCard('Total Revenue', PM.formatINR(d.totalRevenue), 'bi-currency-rupee', '#ECFDF5', '#059669')}
            ${kpiCard('Low Stock Alerts', d.lowStockCount, 'bi-exclamation-triangle', '#FEF2F2', '#DC2626')}
        </div>
        <div class="row g-3 mb-4">
            <div class="col-lg-7">
                <div class="pm-table-card p-3 h-100">
                    <h6 class="fw-bold mb-3">Monthly Revenue (Last 6 Months)</h6>
                    <canvas id="revChart" height="120"></canvas>
                </div>
            </div>
            <div class="col-lg-5">
                <div class="pm-table-card p-3 h-100">
                    <h6 class="fw-bold mb-3">Category-wise Sales</h6>
                    <canvas id="catChart" height="160"></canvas>
                </div>
            </div>
        </div>
        <div class="row g-3">
            <div class="col-lg-6">
                <div class="pm-table-card p-3 h-100">
                    <h6 class="fw-bold mb-3">Top 5 Selling Products</h6>
                    <canvas id="topChart" height="150"></canvas>
                </div>
            </div>
            <div class="col-lg-6">
                <div class="pm-table-card p-3 h-100">
                    <h6 class="fw-bold mb-2">Low Stock Alerts</h6>
                    <div class="table-responsive">
                        <table class="table table-sm mb-0">
                            <thead class="table-light"><tr><th>Product</th><th>Stock</th><th>Min</th><th>Status</th></tr></thead>
                            <tbody>
                                ${d.lowStockProducts.length ? d.lowStockProducts.slice(0, 6).map(p => `
                                    <tr>
                                        <td class="small fw-semibold">${PM.escapeHtml(p.name)}</td>
                                        <td class="text-danger fw-bold">${p.currentStock}</td>
                                        <td>${p.minStock}</td>
                                        <td><span class="badge bg-danger-subtle text-danger-emphasis">Restock</span></td>
                                    </tr>`).join('') : `<tr><td colspan="4" class="text-muted text-center">All products healthy!</td></tr>`}
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
        <div class="pm-table-card p-3 mt-3">
            <h6 class="fw-bold mb-2">Recent Sales</h6>
            <div class="table-responsive">
                <table class="table table-sm align-middle mb-0">
                    <thead class="table-light"><tr><th>Invoice</th><th>Customer</th><th>Channel</th><th>Total</th><th>Status</th></tr></thead>
                    <tbody>
                        ${d.recentSales.map(s => `
                            <tr>
                                <td class="fw-semibold">${PM.escapeHtml(s.invoiceNumber)}</td>
                                <td>${PM.escapeHtml(s.customerName)}</td>
                                <td><span class="badge bg-light text-dark border">${PM.escapeHtml(s.saleChannel)}</span></td>
                                <td class="fw-bold text-success">${PM.formatINR(s.totalAmount)}</td>
                                <td><span class="badge ${s.paymentStatus === 'SUCCESS' ? 'bg-success' : 'bg-danger'}">${PM.escapeHtml(s.paymentStatus)}</span></td>
                            </tr>`).join('')}
                    </tbody>
                </table>
            </div>
        </div>`;

    adminCharts.push(new Chart(document.getElementById('revChart'), {
        type: 'bar',
        data: {
            labels: d.monthlyRevenue.map(x => x.month),
            datasets: [{ label: 'Revenue (₹)', data: d.monthlyRevenue.map(x => x.revenue), backgroundColor: '#16A34A', borderRadius: 6 }]
        },
        options: { responsive: true, plugins: { legend: { display: false } } }
    }));

    adminCharts.push(new Chart(document.getElementById('catChart'), {
        type: 'doughnut',
        data: {
            labels: d.categorySales.map(x => x.categoryName),
            datasets: [{ data: d.categorySales.map(x => x.revenue), backgroundColor: ['#0B2545','#16A34A','#F97316','#2563EB','#7C3AED','#0D9488','#EAB308','#DC2626'] }]
        },
        options: { responsive: true }
    }));

    adminCharts.push(new Chart(document.getElementById('topChart'), {
        type: 'bar',
        data: {
            labels: d.topProducts.map(x => x.productName),
            datasets: [{ label: 'Units Sold', data: d.topProducts.map(x => x.unitsSold), backgroundColor: '#0B2545', borderRadius: 6 }]
        },
        options: { indexAxis: 'y', responsive: true, plugins: { legend: { display: false } } }
    }));
}

function kpiCard(label, value, icon, bg, color) {
    return `
    <div class="col-6 col-xl-2">
        <div class="pm-kpi-card">
            <div class="pm-kpi-icon mb-2" style="background:${bg};color:${color}"><i class="bi ${icon}"></i></div>
            <div class="small text-muted fw-semibold">${label}</div>
            <div class="fs-5 fw-bold text-dark">${value}</div>
        </div>
    </div>`;
}

async function renderProducts() {
    [adminProducts, adminCategories, adminSuppliers, adminLocations] = await Promise.all([
        PM.api('/api/admin/products'), PM.api('/api/admin/categories'),
        PM.api('/api/admin/suppliers'), PM.api('/api/admin/locations')
    ]);
    const jpgCount = adminProducts.filter(p => /\.(jpg|jpeg|png|webp)$/i.test(p.imageUrl || '')).length;
    const svgCount = adminProducts.filter(p => /\.svg$/i.test(p.imageUrl || '') && !/needs-image|default\.svg/i.test(p.imageUrl || '')).length;
    const missCount = adminProducts.length - jpgCount - svgCount;
    document.getElementById('adminContent').innerHTML = `
        <div class="row g-2 mb-3">
            <div class="col-4"><div class="pm-kpi-card py-2 px-3"><div class="small text-muted fw-semibold">Real / Studio Photos</div><div class="fs-5 fw-bold text-success">${jpgCount}</div></div></div>
            <div class="col-4"><div class="pm-kpi-card py-2 px-3"><div class="small text-muted fw-semibold">Illustrations (SVG)</div><div class="fs-5 fw-bold text-warning">${svgCount}</div></div></div>
            <div class="col-4"><div class="pm-kpi-card py-2 px-3"><div class="small text-muted fw-semibold">Missing / Pending</div><div class="fs-5 fw-bold text-danger">${missCount}</div></div></div>
        </div>
        <div class="d-flex justify-content-end mb-3">
            <button class="btn pm-btn-primary" onclick="openProductForm()"><i class="bi bi-plus-lg me-1"></i>Add Product</button>
        </div>
        <div class="pm-table-card">
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="table-light"><tr><th>SKU</th><th>Name</th><th>Category</th><th>Price</th><th>Stock</th><th>Location</th><th>Actions</th></tr></thead>
                    <tbody>
                        ${adminProducts.map(p => `
                            <tr>
                                <td class="small fw-semibold">${PM.escapeHtml(p.sku)}</td>
                                <td>
                                    <div class="d-flex align-items-center gap-2">
                                        <img src="${PM.escapeHtml(p.imageUrl || '/images/products/default.svg')}" alt="${PM.escapeHtml(p.name)}" width="46" height="36" class="rounded-2 border bg-light p-1 flex-shrink-0" style="object-fit:contain" onerror="PM.productImgFallback(this)">
                                        <div><strong>${PM.escapeHtml(p.name)}</strong><div class="small text-muted">${PM.escapeHtml(p.brand)} • ${PM.escapeHtml(p.unit || 'unit')}</div></div>
                                    </div>
                                </td>
                                <td>${PM.escapeHtml(p.categoryName)}</td>
                                <td>${PM.formatINR(p.sellingPrice)}</td>
                                <td><span class="badge ${p.lowStock ? 'bg-danger' : 'bg-success'}">${p.currentStock}</span></td>
                                <td class="small">${p.location ? PM.escapeHtml(p.location.aisleCode + ' / ' + p.location.shelfCode) : '-'}</td>
                                <td>
                                    <button class="btn btn-sm btn-outline-primary" onclick='openProductForm(${p.id})'><i class="bi bi-pencil"></i></button>
                                    <button class="btn btn-sm btn-outline-danger" onclick="deactivateProduct(${p.id})"><i class="bi bi-trash"></i></button>
                                </td>
                            </tr>`).join('')}
                    </tbody>
                </table>
            </div>
        </div>`;
}

function openProductForm(productId = null) {
    const p = productId ? adminProducts.find(x => x.id === productId) : null;
    document.getElementById('adminModalTitle').textContent = p ? 'Edit Product' : 'Add New Product';
    document.getElementById('adminModalBody').innerHTML = `
        <form id="prodForm">
            <div class="row g-2">
                <div class="col-md-4"><label class="form-label small fw-semibold">SKU</label><input class="form-control" id="pfSku" value="${PM.escapeHtml(p?.sku || '')}" required></div>
                <div class="col-md-8"><label class="form-label small fw-semibold">Product Name</label><input class="form-control" id="pfName" value="${PM.escapeHtml(p?.name || '')}" required></div>
                <div class="col-md-4"><label class="form-label small fw-semibold">Brand</label><input class="form-control" id="pfBrand" value="${PM.escapeHtml(p?.brand || '')}" required></div>
                <div class="col-md-4"><label class="form-label small fw-semibold">Category</label>
                    <select class="form-select" id="pfCat">${adminCategories.map(c => `<option value="${c.id}" ${p?.categoryId === c.id ? 'selected' : ''}>${PM.escapeHtml(c.name)}</option>`).join('')}</select></div>
                <div class="col-md-4"><label class="form-label small fw-semibold">Supplier</label>
                    <select class="form-select" id="pfSup">${adminSuppliers.map(s => `<option value="${s.id}" ${p?.supplierId === s.id ? 'selected' : ''}>${PM.escapeHtml(s.name)}</option>`).join('')}</select></div>
                <div class="col-md-3"><label class="form-label small fw-semibold">Selling Price</label><input type="number" step="0.01" class="form-control" id="pfSell" value="${p?.sellingPrice ?? ''}" required></div>
                <div class="col-md-3"><label class="form-label small fw-semibold">Cost Price</label><input type="number" step="0.01" class="form-control" id="pfCost" value="${p?.costPrice ?? ''}" required></div>
                <div class="col-md-3"><label class="form-label small fw-semibold">Stock</label><input type="number" class="form-control" id="pfStock" value="${p?.currentStock ?? 20}" ${p ? 'readonly' : ''} required></div>
                <div class="col-md-3"><label class="form-label small fw-semibold">Min Stock</label><input type="number" class="form-control" id="pfMin" value="${p?.minStock ?? 10}" required></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Store Location</label>
                    <select class="form-select" id="pfLoc"><option value="">-- Select --</option>${adminLocations.map(l => `<option value="${l.id}" ${p?.location?.id === l.id ? 'selected' : ''}>${PM.escapeHtml(l.code + ' - ' + l.name)}</option>`).join('')}</select></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Image URL</label>
                    <div class="input-group">
                        <input class="form-control" id="pfImg" value="${PM.escapeHtml(p?.imageUrl || '/images/products/default.svg')}" oninput="const pv=document.getElementById('pfImgPreview'); if(pv) pv.src=this.value || '/images/products/default.svg';">
                        <span class="input-group-text bg-light p-1"><img id="pfImgPreview" src="${PM.escapeHtml(p?.imageUrl || '/images/products/default.svg')}" width="34" height="26" style="object-fit:contain" onerror="PM.productImgFallback(this)"></span>
                    </div>
                </div>
                <div class="col-12"><label class="form-label small fw-semibold">Description</label><textarea class="form-control" id="pfDesc" rows="2">${PM.escapeHtml(p?.description || '')}</textarea></div>
            </div>
            <button class="btn pm-btn-primary mt-3 px-4" type="submit">${p ? 'Update Product' : 'Create Product'}</button>
        </form>`;
    document.getElementById('prodForm').onsubmit = async e => {
        e.preventDefault();
        const body = {
            sku: document.getElementById('pfSku').value,
            name: document.getElementById('pfName').value,
            brand: document.getElementById('pfBrand').value,
            categoryId: Number(document.getElementById('pfCat').value),
            supplierId: Number(document.getElementById('pfSup').value) || null,
            sellingPrice: Number(document.getElementById('pfSell').value),
            costPrice: Number(document.getElementById('pfCost').value),
            currentStock: Number(document.getElementById('pfStock').value),
            minStock: Number(document.getElementById('pfMin').value),
            storeLocationId: Number(document.getElementById('pfLoc').value) || null,
            imageUrl: document.getElementById('pfImg').value,
            description: document.getElementById('pfDesc').value
        };
        try {
            if (p) await PM.api(`/api/admin/products/${p.id}`, { method: 'PUT', body });
            else await PM.api('/api/admin/products', { method: 'POST', body });
            bootstrap.Modal.getInstance(document.getElementById('adminModal')).hide();
            PM.toast('Product saved!', 'success');
            renderProducts();
        } catch (err) { PM.toast(err.message, 'danger'); }
    };
    new bootstrap.Modal(document.getElementById('adminModal')).show();
}

async function deactivateProduct(id) {
    if (!confirm('Deactivate this product?')) return;
    await PM.api(`/api/admin/products/${id}`, { method: 'DELETE' });
    PM.toast('Product deactivated', 'info');
    renderProducts();
}

async function renderCategories() {
    const cats = await PM.api('/api/admin/categories');
    document.getElementById('adminContent').innerHTML = `
        <div class="pm-table-card"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>Name</th><th>Slug</th><th>Description</th><th>Active</th></tr></thead>
        <tbody>${cats.map(c => `<tr><td class="fw-semibold">${PM.escapeHtml(c.name)}</td><td><code>${PM.escapeHtml(c.slug)}</code></td><td class="small text-muted">${PM.escapeHtml(c.description || '')}</td><td><span class="badge ${c.active ? 'bg-success' : 'bg-secondary'}">${c.active ? 'Active' : 'Inactive'}</span></td></tr>`).join('')}</tbody></table></div>`;
}

async function renderSuppliers() {
    const list = await PM.api('/api/admin/suppliers');
    document.getElementById('adminContent').innerHTML = `
        <div class="pm-table-card"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>Name</th><th>Contact</th><th>Email</th><th>Phone</th><th>City</th></tr></thead>
        <tbody>${list.map(s => `<tr><td class="fw-semibold">${PM.escapeHtml(s.name)}</td><td>${PM.escapeHtml(s.contactPerson || '')}</td><td>${PM.escapeHtml(s.email || '')}</td><td>${PM.escapeHtml(s.phone || '')}</td><td>${PM.escapeHtml(s.city || '')}</td></tr>`).join('')}</tbody></table></div>`;
}

async function renderCustomers() {
    adminCustomersCache = await PM.api('/api/admin/customers');
    document.getElementById('adminContent').innerHTML = `
        <div class="card border-0 shadow-sm rounded-4 p-3 mb-3">
            <div class="row g-2 align-items-center">
                <div class="col-md-5"><input type="search" class="form-control form-control-sm" id="admCustSearch" placeholder="Search by name or email..." oninput="filterAdminCustomers()"></div>
                <div class="col-md-3"><select class="form-select form-select-sm" id="admCustStatus" onchange="filterAdminCustomers()"><option value="">All Status</option><option value="active">Active</option><option value="sample">Pending / Sample</option></select></div>
                <div class="col-md-4 text-md-end small text-muted"><strong id="admCustCount">${adminCustomersCache.length}</strong> customer(s)</div>
            </div>
        </div>
        <div class="pm-table-card"><div class="table-responsive"><table class="table table-hover align-middle mb-0">
            <thead class="table-light"><tr><th>ID</th><th>Customer Name</th><th>Email</th><th>Phone</th><th>Registered</th><th>Orders</th><th>Total Spent</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody id="admCustBody"></tbody>
        </table></div></div>`;
    filterAdminCustomers();
}

function filterAdminCustomers() {
    const q = (document.getElementById('admCustSearch')?.value || '').trim().toLowerCase();
    const st = document.getElementById('admCustStatus')?.value || '';
    const list = adminCustomersCache.filter(c =>
        (!q || (c.fullName || '').toLowerCase().includes(q) || (c.email || '').toLowerCase().includes(q)) &&
        (!st || (st === 'active' ? c.active : !c.active))
    );
    document.getElementById('admCustCount').textContent = list.length;
    document.getElementById('admCustBody').innerHTML = list.length ? list.map(u => `
        <tr>
            <td class="small text-muted">#${u.customerId}</td>
            <td><strong>${PM.escapeHtml(u.fullName)}</strong><div class="small text-muted">${PM.escapeHtml(u.city || '')}</div></td>
            <td class="small">${PM.escapeHtml(u.email)}</td>
            <td class="small">${PM.escapeHtml(u.phone || '-')}</td>
            <td class="small">${u.registrationDate ? new Date(u.registrationDate).toLocaleDateString() : '-'}</td>
            <td><span class="badge bg-light text-dark border">${u.totalOrders || 0}</span></td>
            <td class="fw-bold text-success">${PM.formatINR(u.totalSpent)}</td>
            <td><span class="badge ${u.active ? 'bg-success' : 'bg-secondary'}">${u.active ? 'Active' : 'Sample Profile'}</span></td>
            <td><button class="btn btn-sm btn-outline-primary" onclick="viewAdminCustomerOrders(${u.id}, '${PM.escapeHtml(u.fullName)}')">History</button></td>
        </tr>`).join('') : `<tr><td colspan="9" class="text-center text-muted py-4">No matching customers found.</td></tr>`;
}

async function viewAdminCustomerOrders(userId, name) {
    const orders = await PM.api(`/api/admin/customers/${userId}/orders`);
    document.getElementById('adminModalTitle').textContent = `Purchase History – ${name}`;
    document.getElementById('adminModalBody').innerHTML = orders.length ? orders.map(o => `
        <div class="card border rounded-3 mb-2"><div class="card-body py-2 px-3">
            <div class="d-flex justify-content-between align-items-center">
                <div><strong>${PM.escapeHtml(o.invoiceNumber)}</strong> <span class="badge bg-light text-dark border ms-1">${PM.escapeHtml(o.saleChannel)}</span> <span class="badge ${o.paymentStatus === 'SUCCESS' ? 'bg-success' : 'bg-danger'} ms-1">${PM.escapeHtml(o.paymentStatus)}</span></div>
                <strong class="text-success">${PM.formatINR(o.totalAmount)}</strong>
            </div>
            <div class="small text-muted">${new Date(o.createdAt).toLocaleString()} • ${o.items.length} item(s) • ${PM.escapeHtml(o.orderStatus)}</div>
        </div></div>`).join('') : `<p class="text-muted text-center py-4">No orders yet for this customer.</p>`;
    new bootstrap.Modal(document.getElementById('adminModal')).show();
}

async function renderStaff() {
    adminStaffCache = await PM.api('/api/admin/staff');
    document.getElementById('adminContent').innerHTML = `
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
            <input type="search" class="form-control form-control-sm" id="admStaffSearch" placeholder="Search staff by name, email, designation..." style="max-width:340px" oninput="filterAdminStaff()">
            <button class="btn pm-btn-primary" onclick="openAddStaffModal()"><i class="bi bi-person-plus me-1"></i>Add Staff Account</button>
        </div>
        <div class="pm-table-card"><div class="table-responsive"><table class="table table-hover align-middle mb-0">
            <thead class="table-light"><tr><th>ID</th><th>Full Name</th><th>Email</th><th>Phone</th><th>Designation</th><th>Department</th><th>Joined</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody id="admStaffBody"></tbody>
        </table></div></div>`;
    filterAdminStaff();
}

function filterAdminStaff() {
    const q = (document.getElementById('admStaffSearch')?.value || '').trim().toLowerCase();
    const list = adminStaffCache.filter(u =>
        !q || (u.fullName || '').toLowerCase().includes(q) || (u.email || '').toLowerCase().includes(q) ||
        (u.designation || '').toLowerCase().includes(q) || (u.department || '').toLowerCase().includes(q)
    );
    document.getElementById('admStaffBody').innerHTML = list.length ? list.map(u => `
        <tr>
            <td class="small text-muted">#${u.id}</td>
            <td class="fw-semibold">${PM.escapeHtml(u.fullName)}</td>
            <td class="small">${PM.escapeHtml(u.email)}</td>
            <td class="small">${PM.escapeHtml(u.phone || '-')}</td>
            <td>${PM.escapeHtml(u.designation || 'Staff')}</td>
            <td class="small">${PM.escapeHtml(u.department || 'Store Operations')}</td>
            <td class="small">${PM.escapeHtml(u.joiningDate || '-')}</td>
            <td><span class="badge ${u.active ? 'bg-success' : 'bg-warning text-dark'}">${u.active ? 'Active' : 'Pending Activation'}</span></td>
            <td class="text-nowrap">
                <button class="btn btn-sm btn-outline-primary" onclick="openEditStaffModal(${u.id})"><i class="bi bi-pencil"></i></button>
                <button class="btn btn-sm btn-outline-secondary" onclick="toggleUser(${u.id}, ${!u.active})">${u.active ? 'Disable' : 'Activate'}</button>
            </td>
        </tr>`).join('') : `<tr><td colspan="9" class="text-center text-muted py-4">No staff members found.</td></tr>`;
}

function openAddStaffModal() {
    const today = new Date().toISOString().slice(0, 10);
    document.getElementById('adminModalTitle').textContent = 'Create Staff Account';
    document.getElementById('adminModalBody').innerHTML = `
        <form id="staffForm">
            <div class="row g-2">
                <div class="col-md-6"><label class="form-label small fw-semibold">Full Name</label><input class="form-control" id="sfName" required></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Email</label><input type="email" class="form-control" id="sfEmail" required></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Phone</label><input class="form-control" id="sfPhone" placeholder="+91-..."></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Joining Date</label><input type="date" class="form-control" id="sfJoin" value="${today}"></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Designation</label><input class="form-control" id="sfDesig" value="Sales Executive"></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Department</label><input class="form-control" id="sfDept" value="Store Operations"></div>
                <div class="col-12"><label class="form-label small fw-semibold">Password (min 6 chars)</label><input type="password" class="form-control" id="sfPass" minlength="6" required></div>
            </div>
            <button type="submit" class="btn pm-btn-primary mt-3">Create Staff</button>
        </form>`;
    document.getElementById('staffForm').onsubmit = async e => {
        e.preventDefault();
        try {
            await PM.api('/api/admin/staff', {
                method: 'POST',
                body: {
                    fullName: sfName.value, email: sfEmail.value, phone: sfPhone.value,
                    designation: sfDesig.value, department: sfDept.value, joiningDate: sfJoin.value,
                    password: sfPass.value, role: 'STAFF'
                }
            });
            bootstrap.Modal.getInstance(document.getElementById('adminModal')).hide();
            PM.toast('Staff account created!', 'success');
            renderStaff();
        } catch (err) { PM.toast(err.message, 'danger'); }
    };
    new bootstrap.Modal(document.getElementById('adminModal')).show();
}

function openEditStaffModal(id) {
    const u = adminStaffCache.find(x => x.id === id);
    if (!u) return;
    document.getElementById('adminModalTitle').textContent = `Edit Staff – ${u.fullName}`;
    document.getElementById('adminModalBody').innerHTML = `
        <form id="editStaffForm">
            <div class="row g-2">
                <div class="col-md-6"><label class="form-label small fw-semibold">Full Name</label><input class="form-control" id="esName" value="${PM.escapeHtml(u.fullName)}" required></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Phone</label><input class="form-control" id="esPhone" value="${PM.escapeHtml(u.phone || '')}"></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Designation</label><input class="form-control" id="esDesig" value="${PM.escapeHtml(u.designation || '')}"></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Department</label><input class="form-control" id="esDept" value="${PM.escapeHtml(u.department || '')}"></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Joining Date</label><input type="date" class="form-control" id="esJoin" value="${PM.escapeHtml(u.joiningDate || '')}"></div>
                <div class="col-md-6"><label class="form-label small fw-semibold">Status</label><select class="form-select" id="esActive"><option value="true" ${u.active ? 'selected' : ''}>Active</option><option value="false" ${!u.active ? 'selected' : ''}>Pending / Inactive</option></select></div>
                <div class="col-12"><label class="form-label small fw-semibold">Set / Reset Login Password (optional, min 6 chars)</label><input type="password" class="form-control" id="esPwd" minlength="6" placeholder="Leave blank to keep existing password"></div>
            </div>
            <button type="submit" class="btn pm-btn-primary mt-3">Save Changes</button>
        </form>`;
    document.getElementById('editStaffForm').onsubmit = async e => {
        e.preventDefault();
        try {
            await PM.api(`/api/admin/staff/${id}`, {
                method: 'PUT',
                body: {
                    fullName: esName.value, phone: esPhone.value, designation: esDesig.value,
                    department: esDept.value, joiningDate: esJoin.value || null,
                    active: esActive.value === 'true',
                    newPassword: esPwd.value ? esPwd.value : null
                }
            });
            bootstrap.Modal.getInstance(document.getElementById('adminModal')).hide();
            PM.toast('Staff details updated!', 'success');
            renderStaff();
        } catch (err) { PM.toast(err.message, 'danger'); }
    };
    new bootstrap.Modal(document.getElementById('adminModal')).show();
}

async function toggleUser(id, active) {
    await PM.api(`/api/admin/users/${id}/toggle?active=${active}`, { method: 'PATCH' });
    renderStaff();
}

async function renderInventory() {
    const [products, txns] = await Promise.all([PM.api('/api/admin/products'), PM.api('/api/staff/inventory/transactions')]);
    document.getElementById('adminContent').innerHTML = `
        <div class="pm-table-card mb-4"><div class="p-3 fw-bold border-bottom">Stock Levels</div>
        <div class="table-responsive"><table class="table table-sm align-middle mb-0"><thead class="table-light"><tr><th>SKU</th><th>Product</th><th>Stock</th><th>Min</th><th>Quick Restock</th></tr></thead>
        <tbody>${products.map(p => `<tr><td>${PM.escapeHtml(p.sku)}</td><td class="fw-semibold">${PM.escapeHtml(p.name)}</td><td><span class="badge ${p.lowStock ? 'bg-danger' : 'bg-success'}">${p.currentStock}</span></td><td>${p.minStock}</td>
        <td><button class="btn btn-sm btn-outline-success" onclick="quickRestock(${p.id}, 20)">+20</button></td></tr>`).join('')}</tbody></table></div></div>
        <div class="pm-table-card"><div class="p-3 fw-bold border-bottom">Recent Inventory Transactions</div>
        <div class="table-responsive"><table class="table table-sm mb-0"><thead class="table-light"><tr><th>Product</th><th>Type</th><th>Change</th><th>Prev → New</th><th>Notes</th></tr></thead>
        <tbody>${txns.slice(0, 20).map(t => `<tr><td>${PM.escapeHtml(t.productName)}</td><td><span class="badge bg-light text-dark border">${PM.escapeHtml(t.transactionType)}</span></td>
        <td class="${t.quantityChange >= 0 ? 'text-success' : 'text-danger'} fw-bold">${t.quantityChange >= 0 ? '+' : ''}${t.quantityChange}</td><td>${t.previousStock} → ${t.newStock}</td><td class="small text-muted">${PM.escapeHtml(t.notes)}</td></tr>`).join('')}</tbody></table></div></div>`;
}

async function quickRestock(productId, qty) {
    await PM.api(`/api/staff/inventory/${productId}/stock`, { method: 'PUT', body: { quantityChange: qty, transactionType: 'RESTOCK', notes: 'Admin quick restock' } });
    PM.toast(`Added +${qty} units`, 'success');
    renderInventory();
}

async function renderSales() {
    adminSalesCache = await PM.api('/api/admin/sales');
    const okSales = adminSalesCache.filter(s => s.paymentStatus === 'SUCCESS');
    const totalRev = okSales.reduce((acc, s) => acc + Number(s.totalAmount || 0), 0);
    document.getElementById('adminContent').innerHTML = `
        <div class="row g-3 mb-3">
            <div class="col-6 col-md-3"><div class="pm-kpi-card"><div class="small text-muted fw-semibold">Total Records</div><div class="fs-4 fw-bold">${adminSalesCache.length}</div></div></div>
            <div class="col-6 col-md-3"><div class="pm-kpi-card"><div class="small text-muted fw-semibold">Successful Sales</div><div class="fs-4 fw-bold text-primary">${okSales.length}</div></div></div>
            <div class="col-6 col-md-6"><div class="pm-kpi-card"><div class="small text-muted fw-semibold">Confirmed Revenue (Successful Only)</div><div class="fs-4 fw-bold text-success">${PM.formatINR(totalRev)}</div></div></div>
        </div>
        <div class="card border-0 shadow-sm rounded-4 p-3 mb-3">
            <div class="row g-2 align-items-end">
                <div class="col-md-3"><label class="form-label small fw-semibold mb-1">Search Invoice / Customer</label><input type="search" class="form-control form-control-sm" id="admSaleSearch" oninput="filterAdminSales()"></div>
                <div class="col-md-2"><label class="form-label small fw-semibold mb-1">Channel</label><select class="form-select form-select-sm" id="admSaleChan" onchange="filterAdminSales()"><option value="">All</option><option value="ONLINE">ONLINE</option><option value="IN_STORE">IN_STORE</option></select></div>
                <div class="col-md-2"><label class="form-label small fw-semibold mb-1">Payment Status</label><select class="form-select form-select-sm" id="admSaleStatus" onchange="filterAdminSales()"><option value="">All</option><option value="SUCCESS">SUCCESS</option><option value="FAILED">FAILED</option><option value="PENDING">PENDING</option></select></div>
                <div class="col-md-2"><label class="form-label small fw-semibold mb-1">From Date</label><input type="date" class="form-control form-control-sm" id="admSaleFrom" onchange="filterAdminSales()"></div>
                <div class="col-md-2"><label class="form-label small fw-semibold mb-1">To Date</label><input type="date" class="form-control form-control-sm" id="admSaleTo" onchange="filterAdminSales()"></div>
                <div class="col-md-1"><button class="btn btn-sm btn-outline-secondary w-100" onclick="admSaleSearch.value='';admSaleChan.value='';admSaleStatus.value='';admSaleFrom.value='';admSaleTo.value='';filterAdminSales()">Reset</button></div>
            </div>
        </div>
        <div class="pm-table-card"><div class="table-responsive"><table class="table table-hover align-middle mb-0">
            <thead class="table-light"><tr><th>Invoice</th><th>Channel</th><th>Customer</th><th>Staff</th><th>Total</th><th>Method</th><th>Payment</th><th>Order</th><th>Date</th><th>Details</th></tr></thead>
            <tbody id="admSalesBody"></tbody>
        </table></div></div>`;
    filterAdminSales();
}

function filterAdminSales() {
    const q = (document.getElementById('admSaleSearch')?.value || '').trim().toLowerCase();
    const ch = document.getElementById('admSaleChan')?.value || '';
    const st = document.getElementById('admSaleStatus')?.value || '';
    const fr = document.getElementById('admSaleFrom')?.value || '';
    const to = document.getElementById('admSaleTo')?.value || '';
    const list = adminSalesCache.filter(s => {
        const dStr = (s.createdAt || '').slice(0, 10);
        return (!q || (s.invoiceNumber || '').toLowerCase().includes(q) || (s.customerName || '').toLowerCase().includes(q)) &&
               (!ch || s.saleChannel === ch) &&
               (!st || s.paymentStatus === st) &&
               (!fr || dStr >= fr) &&
               (!to || dStr <= to);
    });
    document.getElementById('admSalesBody').innerHTML = list.length ? list.map(s => `
        <tr>
            <td class="fw-semibold">${PM.escapeHtml(s.invoiceNumber)}</td>
            <td><span class="badge bg-light text-dark border">${PM.escapeHtml(s.saleChannel)}</span></td>
            <td>${PM.escapeHtml(s.customerName)}</td>
            <td class="small">${PM.escapeHtml(s.processedByName || '-')}</td>
            <td class="fw-bold text-success">${PM.formatINR(s.totalAmount)}</td>
            <td class="small">${PM.escapeHtml(s.paymentMethod)}</td>
            <td><span class="badge ${s.paymentStatus === 'SUCCESS' ? 'bg-success' : s.paymentStatus === 'FAILED' ? 'bg-danger' : 'bg-warning text-dark'}">${PM.escapeHtml(s.paymentStatus)}</span></td>
            <td class="small">${PM.escapeHtml(s.orderStatus)}</td>
            <td class="small">${new Date(s.createdAt).toLocaleString()}</td>
            <td><button class="btn btn-sm btn-outline-primary" onclick="viewAdminInvoice(${s.id})">Invoice</button></td>
        </tr>`).join('') : `<tr><td colspan="10" class="text-center text-muted py-4">No matching sales found.</td></tr>`;
}

async function viewAdminInvoice(saleId) {
    const s = await PM.api(`/api/admin/sales/${saleId}`);
    document.getElementById('adminModalTitle').textContent = `Invoice #${s.invoiceNumber}`;
    document.getElementById('adminModalBody').innerHTML = `
        <div class="row g-2 small mb-3">
            <div class="col-md-6"><strong>Customer:</strong> ${PM.escapeHtml(s.customerName)} (${PM.escapeHtml(s.customerEmail || '-')})</div>
            <div class="col-md-6"><strong>Channel:</strong> ${PM.escapeHtml(s.saleChannel)} • <strong>Method:</strong> ${PM.escapeHtml(s.paymentMethod)}</div>
            <div class="col-md-6"><strong>Staff:</strong> ${PM.escapeHtml(s.processedByName || '-')} • <strong>Date:</strong> ${new Date(s.createdAt).toLocaleString()}</div>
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
    new bootstrap.Modal(document.getElementById('adminModal')).show();
}

async function renderOffers() {
    const [offers, prods] = await Promise.all([PM.api('/api/admin/offers'), PM.api('/api/admin/products')]);
    adminProducts = prods;
    document.getElementById('adminContent').innerHTML = `
        <div class="d-flex justify-content-end mb-3"><button class="btn pm-btn-accent" onclick="openOfferModal()"><i class="bi bi-plus-lg me-1"></i>Create Offer</button></div>
        <div class="pm-table-card"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>Title</th><th>Product</th><th>Discount</th><th>Validity</th><th>Status</th><th>Toggle</th></tr></thead>
        <tbody>${offers.map(o => `<tr><td class="fw-semibold">${PM.escapeHtml(o.title)}</td><td>${PM.escapeHtml(o.productName)}</td><td class="fw-bold text-danger">${Number(o.discountPercent)}%</td><td class="small">${o.startDate} to ${o.endDate}</td>
        <td><span class="badge ${o.validNow ? 'bg-success' : 'bg-secondary'}">${o.validNow ? 'ACTIVE NOW' : 'INACTIVE / EXPIRED'}</span></td>
        <td><button class="btn btn-sm btn-outline-secondary" onclick="toggleOffer(${o.id}, ${!o.active})">${o.active ? 'Deactivate' : 'Activate'}</button></td></tr>`).join('')}</tbody></table></div>`;
}

function openOfferModal() {
    const today = new Date().toISOString().slice(0, 10);
    document.getElementById('adminModalTitle').textContent = 'Create Product Offer';
    document.getElementById('adminModalBody').innerHTML = `
        <form id="offerForm">
            <div class="mb-2"><label class="form-label small fw-semibold">Product</label><select class="form-select" id="ofProd">${adminProducts.map(p => `<option value="${p.id}">${PM.escapeHtml(p.name)} (${PM.formatINR(p.sellingPrice)})</option>`).join('')}</select></div>
            <div class="mb-2"><label class="form-label small fw-semibold">Offer Title</label><input class="form-control" id="ofTitle" required></div>
            <div class="row g-2 mb-3">
                <div class="col-md-4"><label class="form-label small fw-semibold">Discount %</label><input type="number" class="form-control" id="ofPct" min="1" max="90" value="10" required></div>
                <div class="col-md-4"><label class="form-label small fw-semibold">Start Date</label><input type="date" class="form-control" id="ofStart" value="${today}" required></div>
                <div class="col-md-4"><label class="form-label small fw-semibold">End Date</label><input type="date" class="form-control" id="ofEnd" value="${today}" required></div>
            </div>
            <button class="btn pm-btn-accent" type="submit">Save Offer</button>
        </form>`;
    document.getElementById('offerForm').onsubmit = async e => {
        e.preventDefault();
        try {
            await PM.api('/api/admin/offers', { method: 'POST', body: { productId: Number(ofProd.value), title: ofTitle.value, discountPercent: Number(ofPct.value), startDate: ofStart.value, endDate: ofEnd.value, active: true } });
            bootstrap.Modal.getInstance(document.getElementById('adminModal')).hide();
            PM.toast('Offer created!', 'success');
            renderOffers();
        } catch (err) { PM.toast(err.message, 'danger'); }
    };
    new bootstrap.Modal(document.getElementById('adminModal')).show();
}

async function toggleOffer(id, active) {
    await PM.api(`/api/admin/offers/${id}/toggle?active=${active}`, { method: 'PATCH' });
    renderOffers();
}

async function renderLocations() {
    const locs = await PM.api('/api/admin/locations');
    document.getElementById('adminContent').innerHTML = `
        <div class="pm-table-card"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>Code</th><th>Zone Name</th><th>Floor</th><th>Aisle</th><th>Side</th><th>Rack</th><th>Shelf</th></tr></thead>
        <tbody>${locs.map(l => `<tr><td><code>${PM.escapeHtml(l.code)}</code></td><td class="fw-semibold">${PM.escapeHtml(l.name)}</td><td>${PM.escapeHtml(l.floorName)}</td><td>${PM.escapeHtml(l.aisleCode)}</td><td>${PM.escapeHtml(l.side)}</td><td>${PM.escapeHtml(l.rackCode)}</td><td>${PM.escapeHtml(l.shelfCode)}</td></tr>`).join('')}</tbody></table></div>`;
}

async function renderReports() {
    const reps = await PM.api('/api/staff/reports');
    document.getElementById('adminContent').innerHTML = `
        <div class="pm-table-card"><table class="table align-middle mb-0"><thead class="table-light"><tr><th>Product</th><th>Type</th><th>Description</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>${reps.map(r => `<tr><td class="fw-semibold">${PM.escapeHtml(r.productName)}</td><td><span class="badge bg-warning-subtle text-warning-emphasis">${PM.escapeHtml(r.reportType)}</span></td><td class="small">${PM.escapeHtml(r.description)}</td><td><span class="badge bg-secondary">${PM.escapeHtml(r.status)}</span></td>
        <td><button class="btn btn-sm btn-outline-success" onclick="resolveReport(${r.id})">Resolve</button></td></tr>`).join('')}</tbody></table></div>`;
}

async function resolveReport(id) {
    await PM.api(`/api/staff/reports/${id}`, { method: 'PATCH', body: { status: 'RESOLVED', notes: 'Verified and updated by Admin' } });
    PM.toast('Report marked resolved', 'success');
    renderReports();
}

async function renderAudit() {
    const logs = await PM.api('/api/admin/audit-logs');
    document.getElementById('adminContent').innerHTML = `
        <div class="pm-table-card"><table class="table table-sm mb-0"><thead class="table-light"><tr><th>Time</th><th>User</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
        <tbody>${logs.map(a => `<tr><td class="small">${new Date(a.createdAt).toLocaleString()}</td><td class="small">${PM.escapeHtml(a.userEmail)}</td><td><span class="badge bg-light text-dark border">${PM.escapeHtml(a.action)}</span></td><td class="small">${PM.escapeHtml(a.entityType || '')}</td><td class="small text-muted">${PM.escapeHtml(a.details || '')}</td></tr>`).join('')}</tbody></table></div>`;
}
