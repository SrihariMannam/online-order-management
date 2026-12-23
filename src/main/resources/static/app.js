const API = '/api';
const state = { orders: [], products: [], customers: [], orderPage: 0, productPage: 0, customerPage: 0, pageSize: 20 };
const $ = (id) => document.getElementById(id);
const money = (n) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 }).format(Number(n || 0));
const date = (s) => s ? new Date(s).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }) : '—';
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
let noticeTimer;

async function api(path, options = {}) {
  const response = await fetch(API + path, { ...options, headers: { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...options.headers } });
  const text = await response.text();
  let data; try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  if (!response.ok) {
    const message = data?.fieldErrors ? Object.entries(data.fieldErrors).map(([k,v]) => `${k}: ${v}`).join(' · ') : data?.message || data?.error || `Request failed (${response.status})`;
    throw new Error(message);
  }
  return data;
}
function showNotice(message, error = false) {
  const box = $('notice'); box.textContent = message; box.className = `notice${error ? ' error' : ''}`; box.hidden = false;
  clearTimeout(noticeTimer); noticeTimer = setTimeout(() => box.hidden = true, 5000);
}
const query = (obj) => new URLSearchParams(Object.entries(obj).filter(([,v]) => v !== '' && v != null)).toString();
const pageArgs = (page) => `page=${page}&size=${state.pageSize}`;

function setView(view) {
  document.querySelectorAll('.view').forEach(el => el.hidden = el.id !== `${view}-view`);
  document.querySelectorAll('.nav-link').forEach(el => el.classList.toggle('active', el.dataset.view === view));
  $('crumb').textContent = view[0].toUpperCase() + view.slice(1);
  loadView(view);
}
async function loadView(view) {
  try {
    if (view === 'overview') await loadOverview();
    if (view === 'orders') await loadOrders();
    if (view === 'products') await loadProducts();
    if (view === 'customers') await loadCustomers();
  } catch (e) { showNotice(e.message, true); }
}
function emptyRow(cols, label = 'Nothing here yet') { return `<tr><td class="empty" colspan="${cols}">${label}</td></tr>`; }
function pager(host, data, key, reload) {
  $(host).innerHTML = `<span>Page ${data.number + 1} of ${Math.max(1, data.totalPages)} · ${data.totalElements} records</span><button ${data.first ? 'disabled' : ''} data-page="${key}" data-dir="-1">← Previous</button><button ${data.last ? 'disabled' : ''} data-page="${key}" data-dir="1">Next →</button>`;
  $(host).querySelectorAll('button').forEach(b => b.onclick = () => { state[key] = Math.max(0, state[key] + Number(b.dataset.dir)); reload(); });
}
async function loadOverview() {
  const [orders, products, customers] = await Promise.all([
    api(`/orders?${pageArgs(0)}&sort=orderDate,desc`), api(`/products?${pageArgs(0)}&sort=id,desc`), api(`/customers?${pageArgs(0)}&sort=id,desc`)
  ]);
  state.orders = orders.content || []; state.products = products.content || []; state.customers = customers.content || [];
  $('stat-orders').textContent = orders.totalElements ?? 0;
  $('stat-placed').textContent = state.orders.filter(o => ['PLACED', 'PAID'].includes(o.status)).length;
  $('stat-products').textContent = state.products.filter(p => p.active).length;
  $('stat-customers').textContent = customers.totalElements ?? 0;
  $('nav-orders').textContent = orders.totalElements ?? '0'; $('nav-products').textContent = products.totalElements ?? '0'; $('nav-customers').textContent = customers.totalElements ?? '0';
  $('recent-orders').innerHTML = state.orders.length ? state.orders.slice(0, 8).map(orderRow).join('') : emptyRow(7, 'No orders have been placed yet');
  $('recent-orders').querySelectorAll('[data-order]').forEach(b => b.onclick = () => showOrder(Number(b.dataset.order)));
}
function orderRow(o) { return `<tr><td><button class="action-link order-id" data-order="${o.id}">#ORD-${String(o.id).padStart(4, '0')}</button></td><td class="person">Customer ${esc(o.customerId)}</td><td>${esc(date(o.orderDate))}</td><td>${o.items?.length || 0} item${o.items?.length === 1 ? '' : 's'}</td><td class="money">${money(o.totalAmount)}</td><td><span class="badge ${esc(o.status)}">${esc(o.status)}</span></td><td><button class="action-link" data-order="${o.id}">Details ↗</button></td></tr>`; }
async function loadOrders() {
  const params = query({ ...Object.fromEntries(new URLSearchParams(pageArgs(state.orderPage))), status: $('order-status').value, sort: 'orderDate,desc' });
  const data = await api(`/orders?${params}`); state.orders = data.content || [];
  const needle = $('order-search').value.trim().toLowerCase();
  const rows = state.orders.filter(o => !needle || String(o.id).includes(needle));
  $('orders-table').innerHTML = rows.length ? rows.map(o => `<tr><td><button class="action-link order-id" data-order="${o.id}">#ORD-${String(o.id).padStart(4, '0')}</button></td><td class="person">Customer ${esc(o.customerId)}</td><td>${esc(date(o.orderDate))}</td><td>${o.items?.length || 0}</td><td>${money(o.subtotal)}</td><td>${money(o.discount)}</td><td class="money">${money(o.totalAmount)}</td><td><span class="badge ${esc(o.status)}">${esc(o.status)}</span></td><td><div class="row-actions"><button class="action-link" data-order="${o.id}">View</button>${o.status === 'PLACED' ? `<button class="action-link" data-update="${o.id}" data-status="PAID">Pay</button>` : ''}${['PLACED', 'PAID'].includes(o.status) ? `<button class="action-link danger" data-cancel="${o.id}">Cancel</button>` : ''}</div></td></tr>`).join('') : emptyRow(9, 'No matching orders');
  $('orders-table').querySelectorAll('[data-order]').forEach(b => b.onclick = () => showOrder(Number(b.dataset.order)));
  $('orders-table').querySelectorAll('[data-update]').forEach(b => b.onclick = () => updateStatus(Number(b.dataset.update), b.dataset.status));
  $('orders-table').querySelectorAll('[data-cancel]').forEach(b => b.onclick = () => cancelOrder(Number(b.dataset.cancel)));
  pager('orders-pager', data, 'orderPage', loadOrders);
}
async function loadProducts() {
  const data = await api(`/products?${query({ ...Object.fromEntries(new URLSearchParams(pageArgs(state.productPage))), search: $('product-search').value.trim(), active: $('product-active').value, sort: 'id,desc' })}`);
  state.products = data.content || [];
  $('products-table').innerHTML = state.products.length ? state.products.map(p => `<tr><td><div class="person">${esc(p.name)}</div><div class="subtle">${esc(p.description || '')}</div></td><td>${esc(p.sku)}</td><td class="money">${money(p.price)}</td><td>${p.stockQuantity}</td><td><span class="badge ${p.active ? 'SHIPPED' : 'CANCELLED'}">${p.active ? 'ACTIVE' : 'INACTIVE'}</span></td><td><button class="action-link" data-edit-product="${p.id}">Edit</button><button class="action-link" data-stock="${p.id}">Adjust stock</button></td></tr>`).join('') : emptyRow(6, 'No products found');
  $('products-table').querySelectorAll('[data-edit-product]').forEach(b => b.onclick = () => editProduct(Number(b.dataset.editProduct)));
  $('products-table').querySelectorAll('[data-stock]').forEach(b => b.onclick = () => adjustStock(Number(b.dataset.stock)));
  pager('products-pager', data, 'productPage', loadProducts);
}
async function loadCustomers() {
  const data = await api(`/customers?${pageArgs(state.customerPage)}&sort=id,desc`); state.customers = data.content || [];
  const needle = $('customer-search').value.trim().toLowerCase();
  const rows = state.customers.filter(c => !needle || `${c.name} ${c.email} ${c.phone}`.toLowerCase().includes(needle));
  $('customers-table').innerHTML = rows.length ? rows.map(c => `<tr><td><div class="person">${esc(c.name)}</div><div class="subtle">Customer #${c.id}</div></td><td>${esc(c.email)}</td><td>${esc(c.phone)}</td><td>${esc(date(c.createdAt))}</td><td>—</td><td><button class="action-link" data-history="${c.id}">Order history ↗</button></td></tr>`).join('') : emptyRow(6, 'No matching customers');
  $('customers-table').querySelectorAll('[data-history]').forEach(b => b.onclick = () => customerHistory(Number(b.dataset.history)));
  pager('customers-pager', data, 'customerPage', loadCustomers);
}
const modal = $('modal');
function openModal(title, kicker, body, submitText, onSubmit) {
  $('modal-title').textContent = title; $('modal-kicker').textContent = kicker; $('modal-body').innerHTML = body; $('modal-submit').textContent = submitText;
  $('modal-form').onsubmit = async e => { e.preventDefault(); try { await onSubmit(new FormData(e.currentTarget)); modal.close(); } catch (err) { showNotice(err.message, true); } };
  modal.showModal();
}
function field(label, name, value = '', type = 'text', attrs = '') { return `<div class="field"><label for="f-${name}">${label}</label><input id="f-${name}" name="${name}" type="${type}" value="${esc(value)}" ${attrs} required></div>`; }
function productForm(p = {}) {
  openModal(p.id ? 'Edit product' : 'Add product', 'PRODUCT CATALOGUE', `<div class="field-grid">${field('Product name', 'name', p.name)}${field('SKU', 'sku', p.sku)}${field('Price (INR)', 'price', p.price, 'number', 'step="0.01" min="0.01"')}${field('Stock quantity', 'stockQuantity', p.stockQuantity ?? 0, 'number', 'step="1" min="0"')}<div class="field"><label for="f-description">Description</label><textarea id="f-description" name="description">${esc(p.description || '')}</textarea></div><div class="field"><label for="f-active">Availability</label><select id="f-active" name="active"><option value="true" ${p.active !== false ? 'selected' : ''}>Active</option><option value="false" ${p.active === false ? 'selected' : ''}>Inactive</option></select></div></div>`, p.id ? 'Save changes' : 'Create product', async f => {
    const payload = { name: f.get('name'), sku: f.get('sku'), description: f.get('description'), price: Number(f.get('price')), stockQuantity: Number(f.get('stockQuantity')), active: f.get('active') === 'true' };
    await api(`/products${p.id ? `/${p.id}` : ''}`, { method: p.id ? 'PUT' : 'POST', body: JSON.stringify(payload) }); showNotice(p.id ? 'Product updated.' : 'Product created.'); await loadProducts(); await loadOverview();
  });
}
async function editProduct(id) { const p = await api(`/products/${id}`); productForm(p); }
async function adjustStock(id) {
  const p = await api(`/products/${id}`);
  openModal('Adjust stock', `PRODUCT · ${p.sku}`, `${field('Signed quantity change (use a minus sign to remove stock)', 'quantityChange', '', 'number', 'step="1"') }<div class="summary-box">Current available stock: <b>${p.stockQuantity}</b>. The API rejects adjustments that would make stock negative.</div>`, 'Apply adjustment', async f => { await api(`/products/${id}/stock`, { method: 'PATCH', body: JSON.stringify({ quantityChange: Number(f.get('quantityChange')) }) }); showNotice('Stock adjusted.'); await loadProducts(); });
}
function customerForm() {
  openModal('Add customer', 'CUSTOMER DIRECTORY', `${field('Full name', 'name')}${field('Email address', 'email', '', 'email')}${field('Phone number', 'phone', '', 'tel')}`, 'Register customer', async f => { await api('/customers', { method: 'POST', body: JSON.stringify({ name: f.get('name'), email: f.get('email'), phone: f.get('phone') }) }); showNotice('Customer registered.'); await loadCustomers(); await loadOverview(); });
}
async function newOrder() {
  const [pd, cd] = await Promise.all([api('/products?active=true&size=100&sort=name,asc'), api('/customers?size=100&sort=name,asc')]);
  const products = pd.content || [], customers = cd.content || [];
  if (!products.length || !customers.length) { showNotice('Add an active product and a customer before creating an order.', true); return; }
  const options = products.filter(p => p.active && p.stockQuantity > 0).map(p => `<option value="${p.id}">${esc(p.name)} · ${money(p.price)} · ${p.stockQuantity} available</option>`).join('');
  if (!options) { showNotice('There are no active products with stock available.', true); return; }
  openModal('Create order', 'NEW CUSTOMER ORDER', `<div class="field"><label for="customerId">Customer</label><select name="customerId" id="customerId" required>${customers.map(c => `<option value="${c.id}">${esc(c.name)} · ${esc(c.email)}</option>`).join('')}</select></div><div id="order-lines"><div class="line-row"><div class="field"><label>Product</label><select name="productId" required>${options}</select></div><div class="field"><label>Quantity</label><input name="quantity" type="number" value="1" min="1" required></div><button type="button" class="remove-line" title="Remove line">×</button></div></div><button type="button" class="add-line" id="add-line">＋ Add another item</button><div class="summary-box">Prices, stock availability, and any applicable discount are calculated by the order service when placed.</div>`, 'Place order', async f => {
    const items = [...$('order-lines').querySelectorAll('.line-row')].map(row => ({ productId: Number(row.querySelector('[name=productId]').value), quantity: Number(row.querySelector('[name=quantity]').value) }));
    const response = await api('/orders', { method: 'POST', body: JSON.stringify({ customerId: Number(f.get('customerId')), items }) }); showNotice(`Order #ORD-${String(response.id).padStart(4, '0')} placed successfully.`); await loadOrders(); await loadOverview();
  });
  $('add-line').onclick = () => { const first = $('order-lines').querySelector('.line-row'); const clone = first.cloneNode(true); clone.querySelector('[name=quantity]').value = 1; $('order-lines').append(clone); wireRemove(clone); };
  wireRemove($('order-lines').querySelector('.line-row'));
}
function wireRemove(row) { row.querySelector('.remove-line').onclick = () => { if ($('order-lines').querySelectorAll('.line-row').length > 1) row.remove(); }; }
async function showOrder(id) {
  const o = await api(`/orders/${id}`);
  const items = (o.items || []).map(i => `<tr><td>${esc(i.productName || `Product ${i.productId}`)}</td><td>${i.quantity}</td><td>${money(i.unitPrice)}</td><td>${money(i.lineTotal)}</td></tr>`).join('');
  openModal(`Order #ORD-${String(o.id).padStart(4, '0')}`, `CUSTOMER ${o.customerId} · ${date(o.orderDate)}`, `<div><span class="badge ${esc(o.status)}">${esc(o.status)}</span></div><div class="table-wrap"><table style="min-width:0"><thead><tr><th>ITEM</th><th>QTY</th><th>UNIT PRICE</th><th>LINE TOTAL</th></tr></thead><tbody>${items}</tbody></table></div><div class="summary-box">Subtotal: ${money(o.subtotal)}<br>Discount: −${money(o.discount)}<br><b>Total: ${money(o.totalAmount)}</b></div>`, 'Done', async () => {});
  $('modal-submit').type = 'button'; $('modal-submit').onclick = () => modal.close();
}
async function updateStatus(id, status) { try { await api(`/orders/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }); showNotice(`Order status changed to ${status}.`); await loadOrders(); await loadOverview(); } catch (e) { showNotice(e.message, true); } }
async function cancelOrder(id) { if (!confirm(`Cancel order #ORD-${String(id).padStart(4, '0')}? Stock will be restored if cancellation succeeds.`)) return; try { await api(`/orders/${id}/cancel`, { method: 'POST' }); showNotice('Order cancelled and stock restored.'); await loadOrders(); await loadOverview(); await loadProducts(); } catch (e) { showNotice(e.message, true); } }
async function customerHistory(id) {
  const data = await api(`/customers/${id}/orders?page=0&size=50&sort=orderDate,desc`); const rows = data.content || [];
  openModal(`Customer #${id}`, 'ORDER HISTORY', rows.length ? `<div class="table-wrap"><table style="min-width:0"><thead><tr><th>ORDER</th><th>DATE</th><th>TOTAL</th><th>STATUS</th></tr></thead><tbody>${rows.map(o => `<tr><td>#ORD-${String(o.id).padStart(4, '0')}</td><td>${esc(date(o.orderDate))}</td><td>${money(o.totalAmount)}</td><td><span class="badge ${esc(o.status)}">${esc(o.status)}</span></td></tr>`).join('')}</tbody></table></div>` : '<div class="summary-box">No orders for this customer yet.</div>', 'Done', async () => {});
  $('modal-submit').type = 'button'; $('modal-submit').onclick = () => modal.close();
}

document.querySelectorAll('.nav-link,[data-view]').forEach(el => el.addEventListener('click', () => setView(el.dataset.view)));
document.querySelectorAll('[data-action]').forEach(el => el.addEventListener('click', async () => {
  try {
    if (el.dataset.action === 'new-order') await newOrder();
    if (el.dataset.action === 'new-product') productForm();
    if (el.dataset.action === 'new-customer') customerForm();
  } catch (e) { showNotice(e.message, true); }
}));
$('modal-close').onclick = $('modal-cancel').onclick = () => modal.close();
$('order-status').onchange = () => { state.orderPage = 0; loadOrders().catch(e => showNotice(e.message, true)); };
$('order-search').oninput = () => loadOrders().catch(e => showNotice(e.message, true));
$('product-active').onchange = () => { state.productPage = 0; loadProducts().catch(e => showNotice(e.message, true)); };
$('product-search').oninput = () => { clearTimeout(window.productSearchTimer); window.productSearchTimer = setTimeout(() => loadProducts().catch(e => showNotice(e.message, true)), 250); };
$('customer-search').oninput = () => loadCustomers().catch(e => showNotice(e.message, true));
$('refresh-orders').onclick = () => loadOrders().catch(e => showNotice(e.message, true));
$('refresh-products').onclick = () => loadProducts().catch(e => showNotice(e.message, true));
$('refresh-customers').onclick = () => loadCustomers().catch(e => showNotice(e.message, true));
$('today').textContent = new Date().toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });
loadOverview().catch(e => showNotice(`Could not reach the API: ${e.message}`, true));
