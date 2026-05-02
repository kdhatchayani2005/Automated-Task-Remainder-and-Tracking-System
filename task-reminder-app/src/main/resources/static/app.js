/**
 * app.js - Frontend JavaScript for Task Reminder App
 * 
 * Responsibilities:
 *  1. Load and display all tasks from the API
 *  2. Handle form submissions (create / update tasks)
 *  3. Handle delete and mark-complete actions
 *  4. Poll /api/tasks/due every 30 seconds for browser notifications
 *  5. Request Web Notification permission from the user
 */

// ─────────────────────────────────────────────────────────────────────────────
// CONFIGURATION
// ─────────────────────────────────────────────────────────────────────────────

const API_BASE = 'http://localhost:8080/api/tasks';

// Track which task IDs have already fired a notification this session
// (prevents repeat notifications on each 30-second poll)
const notifiedTaskIds = new Set();

// ─────────────────────────────────────────────────────────────────────────────
// STARTUP
// ─────────────────────────────────────────────────────────────────────────────

document.addEventListener('DOMContentLoaded', () => {
    requestNotificationPermission();
    loadTasks();

    // Poll for due reminders every 30 seconds
    setInterval(checkDueReminders, 30000);
});

// ─────────────────────────────────────────────────────────────────────────────
// WEB NOTIFICATIONS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Ask the browser for permission to show notifications.
 * Must be triggered by a user interaction in some browsers.
 * We call it on page load; if denied, notifications just won't show.
 */
function requestNotificationPermission() {
    if ('Notification' in window && Notification.permission === 'default') {
        Notification.requestPermission().then(permission => {
            console.log('Notification permission:', permission);
        });
    }
}

/**
 * Fires a browser notification for a specific task.
 * 
 * @param {Object} task - The task object from the API
 */
function fireNotification(task) {
    if ('Notification' in window && Notification.permission === 'granted') {
        const notification = new Notification(`⏰ Reminder: ${task.title}`, {
            body: task.description || `Deadline: ${formatDateTime(task.deadline)}`,
            icon: 'https://cdn-icons-png.flaticon.com/512/3652/3652267.png',
            tag: `task-${task.id}` // Prevents duplicate toasts for the same task
        });

        // Auto-close the notification after 8 seconds
        setTimeout(() => notification.close(), 8000);

        // Clicking the notification brings the tab into focus
        notification.onclick = () => {
            window.focus();
            notification.close();
        };
    }
}

/**
 * Poll the /api/tasks/due endpoint.
 * Called every 30 seconds via setInterval.
 */
async function checkDueReminders() {
    try {
        const response = await fetch(`${API_BASE}/due`);
        const dueTasks = await response.json();

        dueTasks.forEach(task => {
            // Only notify once per task per session
            if (!notifiedTaskIds.has(task.id)) {
                notifiedTaskIds.add(task.id);
                fireNotification(task);
                showToast(`⏰ Reminder: ${task.title}`, 'warning');
            }
        });
    } catch (error) {
        console.error('Error checking due reminders:', error);
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// LOAD & RENDER TASKS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Fetches all tasks from the API and renders them in the table.
 * This is the main "refresh" function.
 */
async function loadTasks() {
    try {
        showSpinner(true);
        const response = await fetch(API_BASE);

        if (!response.ok) throw new Error(`HTTP ${response.status}`);

        const tasks = await response.json();
        renderTaskTable(tasks);
        updateStats(tasks);
    } catch (error) {
        console.error('Error loading tasks:', error);
        showToast('Failed to load tasks. Is the server running?', 'danger');
    } finally {
        showSpinner(false);
    }
}

/**
 * Renders the task array as rows in the Bootstrap table.
 * 
 * @param {Array} tasks - Array of task objects from the API
 */
function renderTaskTable(tasks) {
    const tbody = document.getElementById('taskTableBody');
    if (!tbody) return;

    if (tasks.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="6" class="text-center text-muted py-4">
                    <i class="bi bi-clipboard-x fs-3 d-block mb-2"></i>
                    No tasks yet. Add your first task!
                </td>
            </tr>`;
        return;
    }

    tbody.innerHTML = tasks.map(task => `
        <tr class="${task.status === 'COMPLETED' ? 'table-success opacity-75' : ''}">
            <td>
                <span class="fw-semibold">${escapeHtml(task.title)}</span>
                ${task.description ? `<br><small class="text-muted">${escapeHtml(task.description)}</small>` : ''}
            </td>
            <td>
                <span class="badge ${task.status === 'COMPLETED' ? 'bg-success' : 'bg-warning text-dark'}">
                    ${task.status}
                </span>
            </td>
            <td class="text-nowrap">${formatDateTime(task.deadline)}</td>
            <td class="text-nowrap">${formatDateTime(task.reminderTime)}</td>
            <td class="text-nowrap text-muted small">${formatDateTime(task.createdAt)}</td>
            <td class="text-nowrap">
                ${task.status === 'PENDING' ? `
                    <button class="btn btn-success btn-sm me-1" onclick="completeTask(${task.id})" title="Mark Complete">
                        <i class="bi bi-check-circle"></i>
                    </button>` : ''}
                <button class="btn btn-outline-primary btn-sm me-1" onclick="editTask(${task.id})" title="Edit">
                    <i class="bi bi-pencil"></i>
                </button>
                <button class="btn btn-outline-danger btn-sm" onclick="deleteTask(${task.id})" title="Delete">
                    <i class="bi bi-trash"></i>
                </button>
            </td>
        </tr>
    `).join('');
}

/**
 * Update the stats cards at the top of the page.
 * 
 * @param {Array} tasks
 */
function updateStats(tasks) {
    const total = tasks.length;
    const pending = tasks.filter(t => t.status === 'PENDING').length;
    const completed = tasks.filter(t => t.status === 'COMPLETED').length;

    const el = (id) => document.getElementById(id);
    if (el('statTotal')) el('statTotal').textContent = total;
    if (el('statPending')) el('statPending').textContent = pending;
    if (el('statCompleted')) el('statCompleted').textContent = completed;
}

// ─────────────────────────────────────────────────────────────────────────────
// TASK ACTIONS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Marks a task as COMPLETED via PUT /api/tasks/{id}/complete
 * 
 * @param {number} id - Task ID
 */
async function completeTask(id) {
    try {
        const response = await fetch(`${API_BASE}/${id}/complete`, { method: 'PUT' });
        if (!response.ok) throw new Error('Failed to complete task');
        showToast('✅ Task marked as completed!', 'success');
        loadTasks(); // Refresh the list
    } catch (error) {
        showToast('Error completing task', 'danger');
    }
}

/**
 * Deletes a task after confirmation via DELETE /api/tasks/{id}
 * 
 * @param {number} id - Task ID
 */
async function deleteTask(id) {
    if (!confirm('Are you sure you want to delete this task?')) return;

    try {
        const response = await fetch(`${API_BASE}/${id}`, { method: 'DELETE' });
        if (!response.ok) throw new Error('Failed to delete task');
        showToast('🗑️ Task deleted.', 'info');
        loadTasks();
    } catch (error) {
        showToast('Error deleting task', 'danger');
    }
}

/**
 * Loads a task into the edit modal or redirects to edit page.
 * 
 * @param {number} id - Task ID
 */
async function editTask(id) {
    try {
        const response = await fetch(`${API_BASE}/${id}`);
        const task = await response.json();

        // Redirect to add-task.html with the task ID as a query param
        window.location.href = `add-task.html?id=${id}`;
    } catch (error) {
        showToast('Error loading task for editing', 'danger');
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ADD / EDIT TASK FORM (used on add-task.html)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Called on add-task.html page load.
 * If URL has ?id=N, we're in EDIT mode - pre-fill the form.
 */
async function initTaskForm() {
    const urlParams = new URLSearchParams(window.location.search);
    const taskId = urlParams.get('id');

    if (taskId) {
        // EDIT MODE
        document.getElementById('formTitle').textContent = 'Edit Task';
        document.getElementById('submitBtn').textContent = 'Update Task';

        try {
            const response = await fetch(`${API_BASE}/${taskId}`);
            const task = await response.json();
            prefillForm(task);
        } catch (error) {
            showToast('Error loading task data', 'danger');
        }
    }
}

/**
 * Pre-fills the form fields for edit mode.
 * 
 * @param {Object} task
 */
function prefillForm(task) {
    setValue('title', task.title);
    setValue('description', task.description);
    setValue('status', task.status);

    // Convert ISO datetime to the format HTML datetime-local input expects
    if (task.deadline) setValue('deadline', toDatetimeLocal(task.deadline));
    if (task.reminderTime) setValue('reminderTime', toDatetimeLocal(task.reminderTime));
}

/**
 * Handles the form submission for creating or updating a task.
 * Called via onsubmit on the form element.
 * 
 * @param {Event} event
 */
async function submitTaskForm(event) {
    event.preventDefault();

    const urlParams = new URLSearchParams(window.location.search);
    const taskId = urlParams.get('id');

    // Build the task object from form inputs
    const taskData = {
        title: getValue('title'),
        description: getValue('description'),
        deadline: getValue('deadline') ? new Date(getValue('deadline')).toISOString() : null,
        reminderTime: getValue('reminderTime') ? new Date(getValue('reminderTime')).toISOString() : null,
        status: getValue('status') || 'PENDING'
    };

    // Choose POST (create) or PUT (update) based on whether we have an ID
    const url = taskId ? `${API_BASE}/${taskId}` : API_BASE;
    const method = taskId ? 'PUT' : 'POST';

    try {
        const response = await fetch(url, {
            method: method,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(taskData)
        });

        if (!response.ok) {
            const errorData = await response.json();
            throw new Error(errorData.error || 'Failed to save task');
        }

        showToast(taskId ? '✅ Task updated!' : '✅ Task created!', 'success');

        // Redirect back to the task list after a short delay
        setTimeout(() => window.location.href = 'index.html', 1200);

    } catch (error) {
        showToast(`Error: ${error.message}`, 'danger');
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// FILTER TASKS
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Filters the task list by status.
 * 
 * @param {string} status - 'ALL', 'PENDING', or 'COMPLETED'
 */
async function filterByStatus(status) {
    // Highlight the active filter button
    document.querySelectorAll('.filter-btn').forEach(btn => btn.classList.remove('active'));
    event.target.classList.add('active');

    try {
        const url = status === 'ALL' ? API_BASE : `${API_BASE}/status/${status}`;
        const response = await fetch(url);
        const tasks = await response.json();
        renderTaskTable(tasks);
    } catch (error) {
        showToast('Error filtering tasks', 'danger');
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// UTILITY FUNCTIONS
// ─────────────────────────────────────────────────────────────────────────────

/** Format a datetime string to a readable local format */
function formatDateTime(dateTimeStr) {
    if (!dateTimeStr) return '—';
    const date = new Date(dateTimeStr);
    return date.toLocaleString('en-IN', {
        day: '2-digit', month: 'short', year: 'numeric',
        hour: '2-digit', minute: '2-digit'
    });
}

/** Convert ISO string to HTML datetime-local format (YYYY-MM-DDTHH:MM) */
function toDatetimeLocal(isoString) {
    if (!isoString) return '';
    return isoString.substring(0, 16); // "2024-12-31T14:30"
}

/** Safely escape HTML to prevent XSS */
function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

/** Get input value by element ID */
function getValue(id) {
    const el = document.getElementById(id);
    return el ? el.value.trim() : '';
}

/** Set input value by element ID */
function setValue(id, value) {
    const el = document.getElementById(id);
    if (el) el.value = value || '';
}

/** Show/hide the loading spinner */
function showSpinner(show) {
    const spinner = document.getElementById('loadingSpinner');
    if (spinner) spinner.style.display = show ? 'block' : 'none';
}

/**
 * Show a Bootstrap toast notification.
 * 
 * @param {string} message
 * @param {string} type - Bootstrap color: 'success', 'danger', 'warning', 'info'
 */
function showToast(message, type = 'info') {
    const container = document.getElementById('toastContainer');
    if (!container) return;

    const toastId = `toast-${Date.now()}`;
    const toastHtml = `
        <div id="${toastId}" class="toast align-items-center text-bg-${type} border-0 mb-2" role="alert">
            <div class="d-flex">
                <div class="toast-body fw-semibold">${message}</div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto"
                        data-bs-dismiss="toast"></button>
            </div>
        </div>`;

    container.insertAdjacentHTML('beforeend', toastHtml);
    const toastEl = document.getElementById(toastId);
    const toast = new bootstrap.Toast(toastEl, { delay: 4000 });
    toast.show();

    // Remove from DOM after it hides
    toastEl.addEventListener('hidden.bs.toast', () => toastEl.remove());
}
