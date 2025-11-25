// Firebase Config
const firebaseConfig = {
    apiKey: "AIzaSyBLQae5g6gQhfo1lvdH_P_KgFTndH-5Xm8",
    authDomain: "localizadorunivida.firebaseapp.com",
    databaseURL: "https://localizadorunivida-default-rtdb.firebaseio.com",
    projectId: "localizadorunivida",
    storageBucket: "localizadorunivida.firebasestorage.app",
    messagingSenderId: "902850801992",
    appId: "1:902850801992:web:placeholder"
};

// Initialize Firebase
firebase.initializeApp(firebaseConfig);
const db = firebase.database();

// State
let state = {
    archives: [],
    users: [],
    locations: [],
    history: [],
    currentUser: null,
    currentHistoryArchive: null // For PDF report
};

// --- UI Helpers ---

function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;

    let icon = 'info-circle';
    if (type === 'success') icon = 'check-circle';
    if (type === 'error') icon = 'exclamation-circle';
    if (type === 'warning') icon = 'exclamation-triangle';

    toast.innerHTML = `
        <i class="fas fa-${icon}"></i>
        <span>${message}</span>
    `;

    container.appendChild(toast);

    // Remove after 3 seconds
    setTimeout(() => {
        toast.style.animation = 'slideInRight 0.4s reverse forwards';
        setTimeout(() => toast.remove(), 400);
    }, 3000);
}

function showLoading() {
    document.getElementById('loading-overlay').classList.remove('hidden');
}

function hideLoading() {
    document.getElementById('loading-overlay').classList.add('hidden');
}

// --- Auth System ---

function checkSession() {
    const user = localStorage.getItem('univida_user');
    if (user) {
        try {
            state.currentUser = JSON.parse(user);
            document.getElementById('login-container').classList.add('hidden');
            document.getElementById('app-container').classList.remove('hidden');
            document.getElementById('current-user-name').textContent = state.currentUser.nombre;
            document.getElementById('current-user-role').textContent = state.currentUser.rol;
            initListeners();
            router('dashboard');
        } catch (e) {
            console.error("Error parsing user session", e);
            localStorage.removeItem('univida_user');
        }
    } else {
        document.getElementById('login-container').classList.remove('hidden');
        document.getElementById('app-container').classList.add('hidden');
    }
}

document.getElementById('login-form').addEventListener('submit', (e) => {
    e.preventDefault();
    const user = document.getElementById('login-user').value;
    const pass = document.getElementById('login-pass').value;
    const errorMsg = document.getElementById('login-error');

    errorMsg.classList.add('hidden');
    errorMsg.textContent = "Verificando...";
    errorMsg.classList.remove('hidden');
    errorMsg.style.color = "#f59e0b";

    db.ref('usuarios').orderByChild('login').equalTo(user).once('value')
        .then(snapshot => {
            if (snapshot.exists()) {
                const userData = Object.values(snapshot.val())[0];
                if (userData.pass === pass) {
                    localStorage.setItem('univida_user', JSON.stringify(userData));
                    checkSession();
                } else {
                    errorMsg.textContent = "Contraseña incorrecta";
                    errorMsg.style.color = "#ef4444";
                }
            } else {
                errorMsg.textContent = "Usuario no encontrado";
                errorMsg.style.color = "#ef4444";
            }
        })
        .catch(err => {
            errorMsg.textContent = "Error de conexión: " + err.message;
            errorMsg.style.color = "#ef4444";
        });
});

window.logout = function () {
    localStorage.removeItem('univida_user');
    location.reload();
};

// --- Router ---
// --- Router ---
function router(view) {
    const content = document.getElementById('content-area');

    // Fade out
    content.style.opacity = '0';
    content.style.transform = 'translateY(10px)';
    content.style.transition = 'opacity 0.3s ease, transform 0.3s ease';

    setTimeout(() => {
        document.querySelectorAll('.nav-item').forEach(el => el.classList.remove('active'));
        const activeLink = document.querySelector(`.nav-item[onclick="router('${view}')"]`);
        if (activeLink) activeLink.classList.add('active');

        const title = document.getElementById('page-title');

        switch (view) {
            case 'dashboard':
                title.textContent = 'Dashboard';
                renderDashboard(content);
                break;
            case 'archives':
                title.textContent = 'Archivos';
                renderArchives(content);
                break;
            case 'users':
                title.textContent = 'Usuarios';
                renderUsers(content);
                break;
            case 'locations':
                title.textContent = 'Ubicaciones';
                renderLocations(content);
                break;
        }

        // Fade in
        requestAnimationFrame(() => {
            content.style.opacity = '1';
            content.style.transform = 'translateY(0)';
        });
    }, 300);
}

// --- Render Functions ---

function renderDashboard(container) {
    container.innerHTML = `
        <div class="stats-grid">
            <div class="card stat-card">
                <div class="stat-icon" style="background: rgba(100, 108, 255, 0.2); color: #646cff;">
                    <i class="fas fa-box-archive"></i>
                </div>
                <div>
                    <div class="stat-value">${state.archives.length}</div>
                    <div class="stat-title">Archivos Totales</div>
                </div>
            </div>
            <div class="card stat-card">
                <div class="stat-icon" style="background: rgba(16, 185, 129, 0.2); color: #10b981;">
                    <i class="fas fa-users"></i>
                </div>
                <div>
                    <div class="stat-value">${state.users.length}</div>
                    <div class="stat-title">Usuarios Activos</div>
                </div>
            </div>
            <div class="card stat-card">
                <div class="stat-icon" style="background: rgba(245, 158, 11, 0.2); color: #f59e0b;">
                    <i class="fas fa-map-marker-alt"></i>
                </div>
                <div>
                    <div class="stat-value">${state.locations.length}</div>
                    <div class="stat-title">Ubicaciones</div>
                </div>
            </div>
        </div>

        <div class="card">
            <h3 style="margin-bottom: 1rem;">Actividad Reciente</h3>
            <div id="history-list">
                ${state.history.slice(0, 10).map(item => `
                    <div style="padding: 1rem; border-bottom: 1px solid #333; display: flex; align-items: center; gap: 1rem;">
                        <div style="width: 40px; height: 40px; background: #333; border-radius: 50%; display: flex; align-items: center; justify-content: center;">
                            <i class="fas fa-clock" style="color: #888;"></i>
                        </div>
                        <div>
                            <div style="font-weight: bold;">${item.cod_archivo || item.codArchivo || 'N/A'}</div>
                            <div style="color: #888; font-size: 0.9rem;">${item.usuario}: ${item.descripcion}</div>
                            <div style="color: #666; font-size: 0.8rem;">${item.fecha_evento || item.fechaEvento}</div>
                        </div>
                    </div>
                `).join('')}
            </div>
        </div>
    `;
}

function renderArchives(container) {
    container.innerHTML = `
        <div class="card">
            <div class="header-actions" style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem;">
                <button class="btn-primary" onclick="openModal('modal-register-archive')">
                    <i class="fas fa-plus"></i> Nuevo Archivo
                </button>
                <div class="search-container">
                    <i class="fas fa-search search-icon" onclick="triggerSearchReport()" style="cursor: pointer;" title="Generar reporte de búsqueda"></i>
                    <input type="text" id="archive-search-input" class="search-bar" style="margin-bottom: 0;" placeholder="Buscar archivo..." onkeyup="filterTable(this, 'archives-table')" onkeypress="if(event.key === 'Enter') triggerSearchReport()">
                </div>
            </div>
            <div class="table-container">
                <table id="archives-table">
                    <thead>
                        <tr>
                            <th>Código</th>
                            <th>Nombre</th>
                            <th>Ubicación</th>
                            <th>Usuario</th>
                            <th>Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${state.archives.map(archive => `
                            <tr>
                                <td style="font-weight: bold;">${archive.codReferencia}</td>
                                <td>${archive.nombreCompleto}</td>
                                <td style="color: #f59e0b;"><i class="fas fa-map-marker-alt"></i> ${archive.idUbicacionFk}</td>
                                <td>${archive.usuarioRegistro}</td>
                                <td>
                                    <button class="btn-icon" title="Hoja de Ruta" onclick="viewArchiveRoute('${archive.id}')" style="color: var(--primary-blue);">
                                        <i class="fas fa-route"></i>
                                    </button>
                                    <button class="btn-icon" title="Historial" onclick="viewHistory('${archive.id}')">
                                        <i class="fas fa-clock"></i>
                                    </button>
                                    <button class="btn-icon" title="Editar" onclick="openEditArchiveModal('${archive.id}')">
                                        <i class="fas fa-edit"></i>
                                    </button>
                                    <button class="btn-icon" title="Mover" onclick="openMoveModal('${archive.id}', '${archive.nombreCompleto}')">
                                        <i class="fas fa-dolly"></i>
                                    </button>
                                    <button class="btn-icon" title="Descargar PDF" onclick="generatePDF('${archive.codReferencia}', '${archive.nombreCompleto}')">
                                        <i class="fas fa-file-pdf"></i>
                                    </button>
                                    <button class="btn-icon danger" title="Eliminar" onclick="deleteArchive('${archive.id}')">
                                        <i class="fas fa-trash"></i>
                                    </button>
                                </td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>
            </div>
        </div>
    `;
}

function renderUsers(container) {
    container.innerHTML = `
        <div class="card">
            <div class="header-actions" style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem;">
                <div class="filters" style="display: flex; gap: 1rem; align-items: center;">
                    <div class="search-container" style="width: 250px;">
                        <i class="fas fa-search search-icon"></i>
                        <input type="text" class="search-bar" style="margin-bottom: 0;" placeholder="Buscar usuario..." onkeyup="filterUsers()">
                    </div>
                    <select id="role-filter" class="search-bar" style="margin-bottom: 0; width: 200px;" onchange="filterUsers()">
                        <option value="">Todos los roles</option>
                        <option value="admin">Admin</option>
                        <option value="pasante">Pasante</option>
                        <option value="user">Usuario</option>
                    </select>
                </div>
                <button class="btn-primary" onclick="openModal('modal-add-user')">
                    <i class="fas fa-user-plus"></i> Nuevo Usuario
                </button>
            </div>
            <div class="table-container">
                <table id="users-table">
                    <thead>
                        <tr>
                            <th>Usuario</th>
                            <th>Rol</th>
                            <th>Tipo</th>
                            <th>Vencimiento</th>
                            <th>Acciones</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${state.users.map(user => {
        const isPasante = user.rol === 'pasante';
        let expirationBadge = '-';
        if (isPasante && user.expiracion) {
            const today = new Date().toISOString().slice(0, 10);
            const isExpired = user.expiracion < today;
            expirationBadge = `<span class="badge ${isExpired ? 'badge-danger' : 'badge-success'}">${user.expiracion}</span>`;
        }

        return `
                            <tr class="user-row" data-role="${user.rol}">
                                <td>
                                    <div style="display: flex; align-items: center; gap: 0.5rem;">
                                        <div style="width: 30px; height: 30px; background: #333; border-radius: 50%; display: flex; align-items: center; justify-content: center;"><i class="fas fa-user"></i></div>
                                        <div>
                                            <div class="user-name">${user.nombre}</div>
                                            <div class="user-login" style="font-size: 0.8rem; color: #888;">@${user.login}</div>
                                        </div>
                                    </div>
                                </td>
                                <td>
                                    <span class="badge ${user.rol === 'admin' ? 'badge-danger' : 'badge-info'}">${user.rol}</span>
                                </td>
                                <td>${user.tipo_personal === 'pasante' ? 'Pasante' : 'Planta'}</td>
                                <td>${expirationBadge}</td>
                                <td>
                                    <button class="btn-icon" title="Editar" onclick="openEditUserModal('${user.id}')">
                                        <i class="fas fa-edit"></i>
                                    </button>
                                    <button class="btn-icon danger" title="Eliminar" onclick="deleteUser('${user.id}')">
                                        <i class="fas fa-trash"></i>
                                    </button>
                                </td>
                            </tr>
                        `}).join('')}
                    </tbody>
                </table>
            </div>
        </div>
    `;
}

function renderLocations(container) {
    container.innerHTML = `
        <div class="card" style="margin-bottom: 1.5rem;">
            <div class="header-actions" style="margin-bottom: 0;">
                <h3 style="margin: 0;">Gestión de Ubicaciones</h3>
                <button class="btn-primary" onclick="openModal('modal-add-location')">
                    <i class="fas fa-plus"></i> Nueva Ubicación
                </button>
            </div>
        </div>

        <div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 1.5rem;">
            ${state.locations.map(loc => `
                <div class="card" style="position: relative;">
                    <div style="position: absolute; top: 0; right: 0; display: flex;">
                        <button class="btn-icon danger" style="margin: 0.5rem;" onclick="deleteLocation('${loc.id}')" title="Eliminar Ubicación">
                            <i class="fas fa-trash"></i>
                        </button>
                        <div style="padding: 0.5rem 1rem; background: rgba(245, 158, 11, 0.2); color: #f59e0b; border-bottom-left-radius: 8px; font-weight: bold;">
                            ${loc.id}
                        </div>
                    </div>
                    
                    <div style="display: flex; align-items: center; gap: 1rem; margin-bottom: 1rem;">
                        <div style="width: 48px; height: 48px; background: rgba(245, 158, 11, 0.2); color: #f59e0b; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 1.5rem;">
                            <i class="fas fa-map-pin"></i>
                        </div>
                        <h3>${loc.deposito}</h3>
                    </div>
                    <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1rem;">
                        <div class="location-stat">
                            <div class="label">Estante</div>
                            <div class="value">${loc.estante}</div>
                        </div>
                        <div class="location-stat">
                            <div class="label">Sección</div>
                            <div class="value">${loc.seccion}</div>
                        </div>
                    </div>
                    <div style="margin-top: 1rem; display: flex; gap: 0.5rem;">
                         <button class="btn-icon full-width" onclick="openEditLocationModal('${loc.id}')" title="Editar Ubicación">
                            <i class="fas fa-edit"></i> Editar
                        </button>
                    </div>
                </div>
            `).join('')}
        </div>
    `;
}

// --- Logic & Helpers ---

// Modals
window.openModal = function (id) {
    // Si el modal tiene su propio overlay (como modal-edit-location)
    const modalElement = document.getElementById(id);

    if (modalElement && modalElement.classList.contains('modal-overlay')) {
        // El elemento ES el overlay
        modalElement.classList.remove('hidden');
        void modalElement.offsetWidth; // Force reflow
        modalElement.classList.add('active');
    } else {
        // El modal está dentro del overlay general
        const overlay = document.getElementById('modal-overlay');
        const modal = document.getElementById(id);

        overlay.classList.remove('hidden');
        void overlay.offsetWidth; // Force reflow
        overlay.classList.add('active');
        modal.classList.remove('hidden');
    }

    // Populate location dropdowns if needed
    if (id === 'modal-register-archive' || id === 'modal-move-archive') {
        const selectId = id === 'modal-register-archive' ? 'reg-location' : 'move-location';
        const select = document.getElementById(selectId);
        select.innerHTML = '<option value="">Seleccione...</option>';
        state.locations.forEach(loc => {
            select.innerHTML += `<option value="${loc.id}">${loc.deposito} - ${loc.estante} - ${loc.seccion}</option>`;
        });
    }
};

window.closeModals = function () {
    // Cerrar overlay general
    const overlay = document.getElementById('modal-overlay');
    if (overlay) {
        overlay.classList.remove('active');
        setTimeout(() => {
            overlay.classList.add('hidden');
            document.querySelectorAll('.modal').forEach(el => el.classList.add('hidden'));
        }, 300);
    }

    // Cerrar modales con overlay propio (como modal-edit-location)
    document.querySelectorAll('.modal-overlay').forEach(modalOverlay => {
        modalOverlay.classList.remove('active');
        setTimeout(() => {
            modalOverlay.classList.add('hidden');
        }, 300);
    });
};

// Register Archive
document.getElementById('form-register-archive').addEventListener('submit', (e) => {
    e.preventDefault();
    const name = document.getElementById('reg-name').value.trim();
    const type = document.getElementById('reg-type').value;
    const number = document.getElementById('reg-number').value.trim();
    const city = document.getElementById('reg-city').value;
    const locationId = document.getElementById('reg-location').value;
    const customDate = document.getElementById('reg-date').value;

    // Validar nombre
    if (name.length < 3) {
        showToast('El nombre debe tener al menos 3 caracteres', 'error');
        return;
    }

    if (!/^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ .,\-]+$/.test(name)) {
        showToast('El nombre solo puede contener letras, números y caracteres básicos (. , -)', 'error');
        return;
    }

    // Validar número
    const num = parseInt(number);
    if (isNaN(num) || num <= 0) {
        showToast('El número debe ser mayor a 0', 'error');
        return;
    }

    const codReferencia = `${type}-${number}-${city}`;
    const id = Date.now().toString();

    let date;
    if (customDate) {
        date = customDate.replace('T', ' ') + ':00';
    } else {
        date = new Date().toISOString().slice(0, 19).replace('T', ' ');
    }

    const newArchive = {
        id: id,
        codReferencia: codReferencia,
        nombreCompleto: name,
        idUbicacionFk: locationId,
        fechaRegistro: date,
        usuarioRegistro: state.currentUser.login
    };

    showLoading();
    db.ref('archivos_registrados/' + id).set(newArchive)
        .then(() => {
            hideLoading();
            showToast('Archivo registrado correctamente', 'success');
            generatePDF(codReferencia, name);
            closeModals();
            e.target.reset();
        })
        .catch(err => {
            hideLoading();
            showToast('Error: ' + err.message, 'error');
        });
});

// Edit Archive
window.openEditArchiveModal = function (id) {
    const archive = state.archives.find(a => a.id === id);
    if (!archive) return;

    document.getElementById('edit-archive-id').value = id;
    document.getElementById('edit-code').value = archive.codReferencia;
    document.getElementById('edit-name').value = archive.nombreCompleto;

    // Populate Location Dropdown
    const select = document.getElementById('edit-location');
    select.innerHTML = '<option value="">Seleccione...</option>';
    state.locations.forEach(loc => {
        const selected = loc.id === archive.idUbicacionFk ? 'selected' : '';
        select.innerHTML += `<option value="${loc.id}" ${selected}>${loc.deposito} - ${loc.estante} - ${loc.seccion}</option>`;
    });

    const dateStr = archive.fechaRegistro.replace(' ', 'T').slice(0, 16);
    document.getElementById('edit-date').value = dateStr;

    openModal('modal-edit-archive');
};

document.getElementById('form-edit-archive').addEventListener('submit', (e) => {
    e.preventDefault();
    const id = document.getElementById('edit-archive-id').value;
    const code = document.getElementById('edit-code').value;
    const name = document.getElementById('edit-name').value;
    const locationId = document.getElementById('edit-location').value;
    const date = document.getElementById('edit-date').value.replace('T', ' ') + ':00';

    showLoading();
    db.ref('archivos_registrados/' + id).update({
        codReferencia: code,
        nombreCompleto: name,
        idUbicacionFk: locationId,
        fechaRegistro: date
    })
        .then(() => {
            hideLoading();
            showToast('Archivo actualizado correctamente', 'success');
            closeModals();
        })
        .catch(err => {
            hideLoading();
            showToast('Error: ' + err.message, 'error');
        });
});

// Delete Archive
window.deleteArchive = function (id) {
    if (confirm('¿Estás seguro de eliminar este archivo? Esta acción no se puede deshacer.')) {
        showLoading();
        db.ref('archivos_registrados/' + id).remove()
            .then(() => {
                hideLoading();
                showToast('Archivo eliminado', 'success');
            })
            .catch(err => {
                hideLoading();
                showToast('Error: ' + err.message, 'error');
            });
    }
};

// Add User
window.toggleUserExpiration = function () {
    const type = document.getElementById('user-type').value;
    const group = document.getElementById('user-expiration-group');
    const dateInput = document.getElementById('user-expiration');

    if (type === 'pasante') {
        group.classList.remove('hidden');
        group.style.display = 'block';
        dateInput.required = true;
        // Default to 3 months from now if empty
        if (!dateInput.value) {
            const d = new Date();
            d.setMonth(d.getMonth() + 3);
            dateInput.value = d.toISOString().split('T')[0];
        }
    } else {
        group.classList.add('hidden');
        group.style.display = 'none';
        dateInput.required = false;
        dateInput.value = '';
    }
};

document.getElementById('form-add-user').addEventListener('submit', (e) => {
    e.preventDefault();
    const name = document.getElementById('user-name').value;
    const login = document.getElementById('user-login').value;
    const pass = document.getElementById('user-pass').value;
    const role = document.getElementById('user-role').value;
    const email = document.getElementById('user-email').value;
    const type = document.getElementById('user-type').value;
    const expiration = document.getElementById('user-expiration').value;

    const id = Date.now().toString();

    // Determinar el rol basado en el tipo de personal
    const finalRole = type === 'pasante' ? 'pasante' : role;

    const newUser = {
        id: id,
        nombre: name,
        login: login,
        pass: pass,
        rol: finalRole,
        email: email,
        expiracion: type === 'pasante' ? expiration : null
    };

    showLoading();
    db.ref('usuarios/' + id).set(newUser)
        .then(() => {
            hideLoading();
            showToast('Usuario creado correctamente', 'success');
            closeModals();
            e.target.reset();
            // Reset visibility
            document.getElementById('user-expiration-group').classList.add('hidden');
            document.getElementById('user-expiration-group').style.display = 'none';
        })
        .catch(err => {
            hideLoading();
            showToast('Error: ' + err.message, 'error');
        });
});

// Edit User
window.openEditUserModal = function (id) {
    const user = state.users.find(u => u.id === id);
    if (!user) return;

    document.getElementById('edit-user-id').value = id;
    document.getElementById('edit-user-name').value = user.nombre;
    document.getElementById('edit-user-login').value = user.login;
    document.getElementById('edit-user-pass').value = user.pass;
    document.getElementById('edit-user-role').value = user.rol;
    document.getElementById('edit-user-email').value = user.email || '';
    document.getElementById('edit-user-type').value = user.rol === 'pasante' ? 'pasante' : 'planta';
    document.getElementById('edit-user-expiration').value = user.expiracion || '';

    toggleEditUserExpiration();
    openModal('modal-edit-user');
};

window.toggleEditUserExpiration = function () {
    const type = document.getElementById('edit-user-type').value;
    const group = document.getElementById('edit-user-expiration-group');
    const dateInput = document.getElementById('edit-user-expiration');

    if (type === 'pasante') {
        group.classList.remove('hidden');
        group.style.display = 'block';
        dateInput.required = true;
        if (!dateInput.value) {
            const d = new Date();
            d.setMonth(d.getMonth() + 3);
            dateInput.value = d.toISOString().split('T')[0];
        }
    } else {
        group.classList.add('hidden');
        group.style.display = 'none';
        dateInput.required = false;
        dateInput.value = '';
    }
};

document.getElementById('form-edit-user').addEventListener('submit', (e) => {
    e.preventDefault();
    const id = document.getElementById('edit-user-id').value;
    const name = document.getElementById('edit-user-name').value;
    const login = document.getElementById('edit-user-login').value;
    const pass = document.getElementById('edit-user-pass').value;
    const role = document.getElementById('edit-user-role').value;
    const email = document.getElementById('edit-user-email').value;
    const type = document.getElementById('edit-user-type').value;
    const expiration = document.getElementById('edit-user-expiration').value;

    showLoading();
    db.ref('usuarios/' + id).update({
        nombre: name,
        login: login,
        pass: pass,
        rol: role,
        email: email,
        expiracion: type === 'pasante' ? expiration : null
    })
        .then(() => {
            hideLoading();
            showToast('Usuario actualizado correctamente', 'success');
            closeModals();
        })
        .catch(err => {
            hideLoading();
            showToast('Error: ' + err.message, 'error');
        });
});

// Add Location
document.getElementById('form-add-location').addEventListener('submit', (e) => {
    e.preventDefault();
    const deposito = document.getElementById('loc-deposito').value;
    const estante = document.getElementById('loc-estante').value;
    const seccion = document.getElementById('loc-seccion').value;

    // Generate ID like UB-00X
    const count = state.locations.length + 1;
    const id = `UB-${String(count).padStart(3, '0')}`;

    const newLocation = {
        id: id,
        deposito: deposito,
        estante: estante,
        seccion: seccion
    };

    showLoading();
    db.ref('ubicaciones/' + id).set(newLocation)
        .then(() => {
            hideLoading();
            showToast('Ubicación creada correctamente: ' + id, 'success');
            closeModals();
            e.target.reset();
        })
        .catch(err => {
            hideLoading();
            showToast('Error: ' + err.message, 'error');
        });
});

// Edit Location
window.openEditLocationModal = function (id) {
    const loc = state.locations.find(l => l.id === id);
    if (!loc) return;

    document.getElementById('edit-loc-id').value = id;
    document.getElementById('edit-loc-deposito').value = loc.deposito;
    document.getElementById('edit-loc-estante').value = loc.estante;
    document.getElementById('edit-loc-seccion').value = loc.seccion;

    openModal('modal-edit-location');
};

document.getElementById('form-edit-location').addEventListener('submit', (e) => {
    e.preventDefault();
    const id = document.getElementById('edit-loc-id').value;
    const deposito = document.getElementById('edit-loc-deposito').value;
    const estante = document.getElementById('edit-loc-estante').value;
    const seccion = document.getElementById('edit-loc-seccion').value;

    showLoading();
    db.ref('ubicaciones/' + id).update({
        deposito: deposito,
        estante: estante,
        seccion: seccion
    })
        .then(() => {
            hideLoading();
            showToast('Ubicación actualizada correctamente', 'success');
            closeModals();
        })
        .catch(err => {
            hideLoading();
            showToast('Error: ' + err.message, 'error');
        });
});

// Delete Location
window.deleteLocation = function (id) {
    if (confirm(`¿Estás seguro de eliminar la ubicación ${id}?`)) {
        showLoading();
        db.ref('ubicaciones/' + id).remove()
            .then(() => {
                hideLoading();
                showToast('Ubicación eliminada', 'success');
            })
            .catch(err => {
                hideLoading();
                showToast('Error: ' + err.message, 'error');
            });
    }
};

// Delete User
window.deleteUser = function (id) {
    if (confirm('¿Estás seguro de eliminar este usuario?')) {
        db.ref('usuarios/' + id).remove();
    }
};

// Move Archive
window.openMoveModal = function (id, name) {
    document.getElementById('move-archive-id').value = id;
    document.getElementById('move-archive-info').textContent = `Moviendo: ${name}`;
    openModal('modal-move-archive');
};

window.confirmMoveArchive = function () {
    const archiveId = document.getElementById('move-archive-id').value;
    const newLocationId = document.getElementById('move-location').value;

    if (!newLocationId) return showToast('Seleccione una ubicación', 'warning');

    // Get current archive to know the old location
    const archive = state.archives.find(a => a.id === archiveId);
    const oldLocationId = archive ? archive.idUbicacionFk : null;

    db.ref('archivos_registrados/' + archiveId).update({ idUbicacionFk: newLocationId });

    const historyId = Date.now().toString();
    const historyEntry = {
        id: historyId,
        codArchivo: archive?.codReferencia || '???',
        tipoEvento: "Movimiento",
        usuario: state.currentUser.login,
        descripcion: "Movimiento Web",
        fechaEvento: new Date().toISOString().slice(0, 19).replace('T', ' '),
        idUbicacionAnterior: oldLocationId,
        idUbicacionNueva: newLocationId
    };
    db.ref('historial/' + historyId).set(historyEntry);

    closeModals();
    showToast('Archivo movido correctamente', 'success');
};

// History Report
window.viewHistory = function (id) {
    const archive = state.archives.find(a => a.id === id);
    if (!archive) return;

    state.currentHistoryArchive = archive;
    document.getElementById('history-archive-title').textContent = `Historial: ${archive.nombreCompleto} (${archive.codReferencia})`;

    const historyItems = state.history.filter(h => (h.cod_archivo || h.codArchivo) === archive.codReferencia);
    const tbody = document.getElementById('history-table-body');

    if (historyItems.length === 0) {
        tbody.innerHTML = '<tr><td colspan="4" style="text-align: center;">No hay movimientos registrados</td></tr>';
    } else {
        tbody.innerHTML = historyItems.map(h => `
            <tr>
                <td>${h.fecha_evento || h.fechaEvento}</td>
                <td>${h.usuario}</td>
                <td>${h.descripcion}</td>
                <td>${h.cod_archivo || h.codArchivo}</td>
            </tr>
        `).join('');
    }

    openModal('modal-history');
};

window.downloadHistoryPDF = function () {
    if (!state.currentHistoryArchive) return;

    const { jsPDF } = window.jspdf;
    const doc = new jsPDF();
    const archive = state.currentHistoryArchive;
    const historyItems = state.history.filter(h => h.cod_archivo === archive.codReferencia);

    // Header
    doc.setFontSize(18);
    doc.text("Reporte de Historial de Archivo", 14, 20);

    doc.setFontSize(12);
    doc.text(`Archivo: ${archive.nombreCompleto}`, 14, 30);
    doc.text(`Código: ${archive.codReferencia}`, 14, 36);
    doc.text(`Serie: ${archive.serie}`, 14, 42);
    doc.text(`Generado por: ${state.currentUser.nombre}`, 14, 48);
    doc.text(`Fecha: ${new Date().toLocaleString()}`, 14, 54);

    // Table
    const tableColumn = ["Fecha", "Usuario", "Descripción", "Detalle"];
    const tableRows = [];

    historyItems.forEach(item => {
        const rowData = [
            item.fecha_evento,
            item.usuario,
            item.descripcion,
            item.cod_archivo
        ];
        tableRows.push(rowData);
    });

    doc.autoTable({
        head: [tableColumn],
        body: tableRows,
        startY: 60,
    });

    doc.save(`Historial_${archive.codReferencia}.pdf`);
};

// --- Hoja de Ruta Archivística ---

window.viewArchiveRoute = function (id) {
    const archive = state.archives.find(a => a.id === id);
    if (!archive) return;

    state.currentHistoryArchive = archive;

    // Render Info
    const infoContainer = document.getElementById('route-archive-info');
    infoContainer.innerHTML = `
        <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 1rem;">
            <div>
                <div style="font-size: 0.8rem; color: var(--text-secondary); text-transform: uppercase;">Archivo</div>
                <div style="font-weight: 700; font-size: 1.1rem; color: var(--primary-dark);">${archive.nombreCompleto}</div>
            </div>
            <div>
                <div style="font-size: 0.8rem; color: var(--text-secondary); text-transform: uppercase;">Código</div>
                <div style="font-weight: 600;">${archive.codReferencia}</div>
            </div>
            <div>
                <div style="font-size: 0.8rem; color: var(--text-secondary); text-transform: uppercase;">Serie</div>
                <div style="font-weight: 600;">${archive.serie}</div>
            </div>
            <div>
                <div style="font-size: 0.8rem; color: var(--text-secondary); text-transform: uppercase;">Ubicación Actual</div>
                <div style="font-weight: 600; color: var(--accent-green);">${getLocationName(archive.idUbicacionFk)}</div>
            </div>
        </div>
    `;

    // Render Timeline
    const timelineContainer = document.getElementById('route-timeline');
    const movements = state.history
        .filter(h => h.cod_archivo === archive.codReferencia || h.codArchivo === archive.codReferencia)
        .sort((a, b) => {
            const dateA = new Date(a.fecha_evento || a.fechaEvento);
            const dateB = new Date(b.fecha_evento || b.fechaEvento);
            return dateA - dateB;
        });

    if (movements.length === 0) {
        timelineContainer.innerHTML = '<div style="text-align: center; padding: 2rem; color: var(--text-secondary);">No hay movimientos registrados para este archivo.</div>';
    } else {
        timelineContainer.innerHTML = movements.map((mov, index) => {
            const isLast = index === movements.length - 1;
            const isFirst = index === 0;
            const date = mov.fecha_evento || mov.fechaEvento;
            const user = mov.usuario;
            const desc = mov.descripcion;

            // Determine location logic
            // If it's a movement, we might have idUbicacionNueva. 
            // If not available (legacy data), we might infer or show "Ubicación Desconocida"
            let locationId = mov.idUbicacionNueva || mov.ubicacion_id;

            // If it's the first entry (Creation), usually it has a location too if we saved it, 
            // but legacy data might not have it in history. We can try to use the current location if it's the only entry,
            // or just show "Registro Inicial".

            let locationName = locationId ? getLocationName(locationId) : (isFirst ? "Ubicación Inicial" : "Ubicación Desconocida");

            // Visual classes
            const markerClass = isLast ? 'current' : (isFirst ? 'initial' : '');
            const badgeClass = isLast ? 'current' : (isFirst ? 'initial' : '');
            const badgeText = isLast ? 'Ubicación Actual' : (isFirst ? 'Origen' : 'Tránsito');

            return `
                <div class="timeline-item">
                    <div class="timeline-marker ${markerClass}">
                        ${index + 1}
                    </div>
                    <div class="timeline-content">
                        <div class="timeline-date">
                            <i class="far fa-clock"></i> ${date}
                        </div>
                        <div class="timeline-location">
                            ${locationName}
                            <span class="timeline-badge ${badgeClass}">${badgeText}</span>
                        </div>
                        <div class="timeline-details">
                            <div class="timeline-detail-item">
                                <span class="timeline-detail-label">Usuario</span>
                                <span class="timeline-detail-value">${user}</span>
                            </div>
                            <div class="timeline-detail-item">
                                <span class="timeline-detail-label">Acción</span>
                                <span class="timeline-detail-value">${desc}</span>
                            </div>
                        </div>
                    </div>
                </div>
            `;
        }).join('');
    }

    openModal('modal-archive-route');
};

window.downloadCurrentRoutePDF = function () {
    if (!state.currentHistoryArchive) return;

    const { jsPDF } = window.jspdf;
    const doc = new jsPDF();
    const archive = state.currentHistoryArchive;
    const movements = state.history
        .filter(h => h.cod_archivo === archive.codReferencia || h.codArchivo === archive.codReferencia)
        .sort((a, b) => {
            const dateA = new Date(a.fecha_evento || a.fechaEvento);
            const dateB = new Date(b.fecha_evento || b.fechaEvento);
            return dateA - dateB;
        });

    // Header Professional
    doc.setFillColor(30, 136, 229); // Primary Blue
    doc.rect(0, 0, 210, 40, 'F');

    doc.setTextColor(255, 255, 255);
    doc.setFontSize(22);
    doc.text("HOJA DE RUTA ARCHIVÍSTICA", 105, 25, { align: 'center' });

    // Info Section
    doc.setTextColor(0, 0, 0);
    doc.setFontSize(10);
    doc.text(`Generado el: ${new Date().toLocaleString()}`, 14, 48);

    doc.setFillColor(240, 242, 245);
    doc.rect(14, 52, 182, 35, 'F');

    doc.setFontSize(12);
    doc.setFont(undefined, 'bold');
    doc.text(`Archivo: ${archive.nombreCompleto}`, 20, 62);

    doc.setFontSize(10);
    doc.setFont(undefined, 'normal');
    doc.text(`Código de Referencia: ${archive.codReferencia}`, 20, 70);
    doc.text(`Serie Documental: ${archive.serie}`, 20, 76);
    doc.text(`Ubicación Actual: ${getLocationName(archive.idUbicacionFk)}`, 20, 82);

    // Timeline
    let yPos = 100;

    doc.setFontSize(14);
    doc.setFont(undefined, 'bold');
    doc.text("Historial de Movimientos", 14, 95);

    doc.setLineWidth(0.5);
    doc.setDrawColor(200, 200, 200);
    doc.line(14, 97, 196, 97);

    movements.forEach((mov, index) => {
        const date = mov.fecha_evento || mov.fechaEvento;
        const user = mov.usuario;
        const desc = mov.descripcion;
        let locationId = mov.idUbicacionNueva || mov.ubicacion_id;
        let locationName = locationId ? getLocationName(locationId) : (index === 0 ? "Ubicación Inicial" : "Ubicación Desconocida");

        // Check page break
        if (yPos > 250) {
            doc.addPage();
            yPos = 20;
        }

        // Marker
        doc.setFillColor(30, 136, 229);
        doc.circle(20, yPos, 3, 'F');

        // Line
        if (index < movements.length - 1) {
            doc.setDrawColor(30, 136, 229);
            doc.setLineWidth(0.5);
            doc.line(20, yPos, 20, yPos + 25);
        }

        // Content
        doc.setFontSize(11);
        doc.setFont(undefined, 'bold');
        doc.text(`${index + 1}. ${locationName}`, 30, yPos + 1);

        doc.setFontSize(9);
        doc.setFont(undefined, 'normal');
        doc.setTextColor(100, 100, 100);
        doc.text(`${date}`, 150, yPos + 1, { align: 'right' });

        doc.setTextColor(0, 0, 0);
        doc.text(`Usuario: ${user}`, 30, yPos + 6);
        doc.text(`Acción: ${desc}`, 30, yPos + 11);

        yPos += 25;
    });

    // Footer
    const pageCount = doc.internal.getNumberOfPages();
    for (let i = 1; i <= pageCount; i++) {
        doc.setPage(i);
        doc.setFontSize(8);
        doc.setTextColor(150, 150, 150);
        doc.text(`Página ${i} de ${pageCount} - Sistema de Localización de Archivos`, 105, 290, { align: 'center' });
    }

    doc.save(`HojaRuta_${archive.codReferencia}.pdf`);
};

function getLocationName(id) {
    if (!id) return 'Sin ubicación';
    const loc = state.locations.find(l => l.id === id);
    return loc ? `${loc.deposito} - ${loc.estante} - ${loc.seccion}` : id;
}

// PDF Generation (QR)
window.generatePDF = function (code, serie, name) {
    const { jsPDF } = window.jspdf;
    const doc = new jsPDF();

    const typeNumber = 4;
    const errorCorrectionLevel = 'L';
    const qr = qrcode(typeNumber, errorCorrectionLevel);
    qr.addData(code);
    qr.make();
    const qrImage = qr.createDataURL(10, 0);

    doc.setFontSize(22);
    doc.text("Código QR - Archivo", 20, 20);

    doc.setFontSize(16);
    doc.text(`Nombre: ${name}`, 20, 40);
    doc.text(`Código: ${code}`, 20, 50);
    doc.text(`Serie: ${serie}`, 20, 60);

    doc.addImage(qrImage, 'GIF', 20, 70, 100, 100);

    doc.save(`QR_${code}.pdf`);
};

// --- Search Report ---

window.triggerSearchReport = function () {
    const input = document.getElementById('archive-search-input');
    const query = input ? input.value.trim() : '';

    if (!query) {
        return showToast('Ingrese un término de búsqueda para generar el reporte', 'warning');
    }

    generateSearchReport(query);
};

window.generateSearchReport = function (query) {
    const { jsPDF } = window.jspdf;
    const doc = new jsPDF();

    // Filter archives same as UI
    const term = query.toLowerCase();
    const filteredArchives = state.archives.filter(archive => {
        return (
            (archive.codReferencia && archive.codReferencia.toLowerCase().includes(term)) ||
            (archive.nombreCompleto && archive.nombreCompleto.toLowerCase().includes(term)) ||
            (archive.serie && archive.serie.toLowerCase().includes(term)) ||
            (archive.usuarioRegistro && archive.usuarioRegistro.toLowerCase().includes(term))
        );
    });

    if (filteredArchives.length === 0) {
        return showToast('No se encontraron archivos con ese criterio', 'info');
    }

    // Header
    doc.setFillColor(30, 136, 229); // Primary Blue
    doc.rect(0, 0, 210, 30, 'F');

    doc.setTextColor(255, 255, 255);
    doc.setFontSize(18);
    doc.text("REPORTE DE BÚSQUEDA DE ARCHIVOS", 105, 18, { align: 'center' });

    // Metadata
    doc.setTextColor(0, 0, 0);
    doc.setFontSize(10);
    doc.text(`Criterio de Búsqueda: "${query}"`, 14, 40);
    doc.text(`Fecha de Generación: ${new Date().toLocaleString()}`, 14, 46);
    doc.text(`Generado por: ${state.currentUser.nombre}`, 14, 52);
    doc.text(`Total encontrados: ${filteredArchives.length}`, 14, 58);

    // Table
    const tableColumn = ["Código", "Nombre", "Serie", "Ubicación", "Usuario", "Fecha"];
    const tableRows = [];

    filteredArchives.forEach(archive => {
        const rowData = [
            archive.codReferencia,
            archive.nombreCompleto,
            archive.serie,
            getLocationName(archive.idUbicacionFk),
            archive.usuarioRegistro,
            archive.fechaRegistro || '-'
        ];
        tableRows.push(rowData);
    });

    doc.autoTable({
        head: [tableColumn],
        body: tableRows,
        startY: 65,
        theme: 'grid',
        headStyles: { fillColor: [30, 136, 229] },
        styles: { fontSize: 8 }
    });

    doc.save(`Reporte_Busqueda_${query.replace(/[^a-z0-9]/gi, '_')}.pdf`);
    showToast('Reporte generado correctamente', 'success');
};

// Filters
window.filterTable = function (input, tableId) {
    const filter = input.value.toUpperCase();
    const table = document.getElementById(tableId);
    const tr = table.getElementsByTagName("tr");

    for (let i = 1; i < tr.length; i++) {
        let visible = false;
        const tds = tr[i].getElementsByTagName("td");
        for (let j = 0; j < tds.length; j++) {
            if (tds[j] && tds[j].textContent.toUpperCase().indexOf(filter) > -1) {
                visible = true;
            }
        }
        tr[i].style.display = visible ? "" : "none";
    }
};

window.filterUsers = function () {
    const text = document.querySelector('.search-bar').value.toUpperCase();
    const role = document.getElementById('role-filter').value;
    const rows = document.querySelectorAll('.user-row');

    rows.forEach(row => {
        const name = row.querySelector('.user-name').textContent.toUpperCase();
        const login = row.querySelector('.user-login').textContent.toUpperCase();
        const userRole = row.getAttribute('data-role');

        const matchesText = name.includes(text) || login.includes(text);
        const matchesRole = role === "" || userRole === role;

        row.style.display = matchesText && matchesRole ? "" : "none";
    });
};

// Data Listeners
function initListeners() {
    db.ref('archivos_registrados').on('value', (snapshot) => {
        const data = snapshot.val();
        state.archives = data ? Object.values(data) : [];
        refreshCurrentView();
    });

    db.ref('usuarios').on('value', (snapshot) => {
        const data = snapshot.val();
        state.users = data ? Object.values(data) : [];
        refreshCurrentView();
    });

    db.ref('ubicaciones').on('value', (snapshot) => {
        const data = snapshot.val();
        state.locations = data ? Object.values(data) : [];
        refreshCurrentView();
    });

    db.ref('historial').on('value', (snapshot) => {
        const data = snapshot.val();
        state.history = data ? Object.values(data).sort((a, b) => new Date(b.fecha_evento) - new Date(a.fecha_evento)) : [];
        refreshCurrentView();
    });
}

function refreshCurrentView() {
    const activeLink = document.querySelector('.nav-item.active');
    if (activeLink) {
        const viewName = activeLink.getAttribute('onclick').match(/'([^']+)'/)[1];
        const content = document.getElementById('content-area');
        if (viewName === 'dashboard') renderDashboard(content);
        if (viewName === 'archives') renderArchives(content);
        if (viewName === 'users') renderUsers(content);
        if (viewName === 'locations') renderLocations(content);
    }
}

// Init
checkSession();
