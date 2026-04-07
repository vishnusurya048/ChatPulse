/* ============================================================
   ChatPulse — main.js  (BUG FIXES: online status, file display, AI_BOT)
   ============================================================ */
'use strict';

const API = { USERS: '/api/chat/users', HISTORY: '/api/chat/history', LOGOUT: '/api/auth/logout' };
const AI_BOT = 'AI_BOT';
const RECONNECT_DELAY_MS = 5000;
const MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB

let stompClient = null, currentPartner = null, reconnectTimer = null;
let typingTimer = null, userStatusMap = {}, lastMessageCount = 0;
let pollTimer = null, pendingFile = null;
let aiResponseTimer = null; // FIX 3: Track AI response timeout

const token    = localStorage.getItem('jwt_token');
const username = localStorage.getItem('username');
const isMobile = () => window.innerWidth < 1024 || /Android|iPhone|iPad|Mobile/i.test(navigator.userAgent);

const FILE_TYPE_MAP = {
  'input-image': { type: 'IMAGE',      icon: '🖼️',  label: 'Image' },
  'input-pdf':   { type: 'PDF',        icon: '📄',  label: 'PDF' },
  'input-word':  { type: 'WORD',       icon: '📝',  label: 'Word' },
  'input-excel': { type: 'EXCEL',      icon: '📊',  label: 'Excel' },
  'input-ppt':   { type: 'POWERPOINT', icon: '📑',  label: 'PowerPoint' },
  'input-txt':   { type: 'TXT',        icon: '🗒️', label: 'Text' },
};

document.addEventListener('DOMContentLoaded', () => {
  if (!token || !username) { window.location.href = '/login.html'; return; }
  document.getElementById('current-username').textContent = username;
  if (Notification.permission === 'default') Notification.requestPermission();
  initEventListeners();
  loadUserList();
  connectWebSocket();
});

function initEventListeners() {
  document.getElementById('logout-btn').addEventListener('click', async () => {
    await fetch(API.LOGOUT, { method: 'POST', headers: authHeaders() }).catch(() => {});
    clearSession();
  });

  const input = document.getElementById('message-input');
  input.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(); }
  });
  input.addEventListener('input', () => autoResizeTextarea(input));
  document.getElementById('send-btn').addEventListener('click', sendMessage);
  document.getElementById('user-search').addEventListener('input', (e) => {
    filterUserList(e.target.value.trim().toLowerCase());
  });

  const backBtn = document.getElementById('back-btn');
  if (isMobile()) backBtn.style.display = 'flex';
  window.addEventListener('resize', () => { backBtn.style.display = isMobile() ? 'flex' : 'none'; });
  backBtn.addEventListener('click', () => {
    document.querySelector('.sidebar').classList.remove('slide-out');
    document.getElementById('chat-panel').classList.add('hidden');
    document.getElementById('empty-state').classList.remove('hidden');
  });

  document.getElementById('attach-btn').addEventListener('click', (e) => {
    e.stopPropagation();
    document.getElementById('attach-menu').classList.toggle('hidden');
  });
  document.addEventListener('click', () => document.getElementById('attach-menu').classList.add('hidden'));

  Object.keys(FILE_TYPE_MAP).forEach(inputId => {
    document.getElementById(inputId).addEventListener('change', (e) => {
      handleFileSelect(e.target.files[0], FILE_TYPE_MAP[inputId]);
      e.target.value = '';
      document.getElementById('attach-menu').classList.add('hidden');
    });
  });

  document.getElementById('cancel-file-btn').addEventListener('click', cancelFile);
}

function handleFileSelect(file, typeInfo) {
  if (!file) return;
  if (file.size > MAX_FILE_SIZE) { alert('File must be under 10MB'); return; }
  const reader = new FileReader();
  reader.onload = (ev) => {
    pendingFile = { base64: ev.target.result, name: file.name, size: file.size, ...typeInfo };
    const previewBar = document.getElementById('file-preview-bar');
    const previewContent = document.getElementById('file-preview-content');
    previewBar.classList.remove('hidden');
    if (typeInfo.type === 'IMAGE') {
      previewContent.innerHTML = `<img src="${ev.target.result}" class="file-preview-img" alt="preview"/> <span class="file-preview-name">${escapeHtml(file.name)}</span>`;
    } else {
      previewContent.innerHTML = `<span class="file-preview-icon">${typeInfo.icon}</span> <span class="file-preview-name">${escapeHtml(file.name)}</span> <span class="file-preview-size">${formatFileSize(file.size)}</span>`;
    }
  };
  reader.readAsDataURL(file);
}

function cancelFile() {
  pendingFile = null;
  document.getElementById('file-preview-bar').classList.add('hidden');
  document.getElementById('file-preview-content').innerHTML = '';
}

function authHeaders() {
  return { 'Content-Type': 'application/json', 'Authorization': `Bearer ${token}` };
}

async function loadUserList() {
  try {
    const res = await fetch(API.USERS, { headers: authHeaders() });
    if (res.status === 401) { clearSession(); return; }
    const users = await res.json();
    renderUserList([{ username: AI_BOT, online: true, email: 'ai_bot@aichat.internal' }, ...users]);
  } catch (err) { console.error('Failed to load users:', err); }
}

function renderUserList(users) {
  const list = document.getElementById('user-list');
  list.innerHTML = '';
  userStatusMap = {};
  if (!users.length) { list.innerHTML = '<li class="user-list-placeholder">No other users yet</li>'; return; }
  users.forEach(u => { userStatusMap[u.username] = { online: u.online }; list.appendChild(buildUserItem(u)); });
}

function buildUserItem(user) {
  const li = document.createElement('li');
  li.className = 'user-item';
  li.dataset.username = user.username;
  const isBot = user.username === AI_BOT;
  const isOnline = user.online === true || isBot;
  li.innerHTML = `
    <div class="user-avatar">
      ${user.username.charAt(0).toUpperCase()}
      <span class="status-pip ${isOnline ? 'online' : ''}"></span>
    </div>
    <div class="user-meta">
      <div class="user-name">${escapeHtml(user.username)}${isBot ? '<span class="ai-badge">AI</span>' : ''}</div>
      <div class="user-status-text">${isOnline ? 'Online' : 'Offline'}</div>
    </div>`;
  li.addEventListener('click', () => openChat(user.username));
  return li;
}

function filterUserList(query) {
  document.querySelectorAll('.user-item').forEach(item => {
    item.style.display = item.dataset.username.toLowerCase().includes(query) ? '' : 'none';
  });
}

async function openChat(partnerUsername) {
  currentPartner = partnerUsername;
  lastMessageCount = 0;
  stopPolling();
  cancelFile();
  clearAiResponseTimer();

  document.querySelectorAll('.user-item').forEach(el => {
    el.classList.toggle('active', el.dataset.username === partnerUsername);
  });

  document.getElementById('empty-state').classList.add('hidden');
  document.getElementById('chat-panel').classList.remove('hidden');

  const isBot = partnerUsername === AI_BOT;

  // ✅ FIX 1: Always read live status from userStatusMap, not stale click arg
  const liveOnline = isBot ? true : (userStatusMap[partnerUsername]?.online === true);

  document.getElementById('chat-avatar').textContent = partnerUsername.charAt(0).toUpperCase();
  document.getElementById('chat-partner-name').textContent = partnerUsername;
  const statusEl = document.getElementById('chat-partner-status');
  statusEl.textContent = liveOnline ? 'Online' : 'Offline';
  statusEl.className   = `chat-header-status ${liveOnline ? 'online' : ''}`;

  if (isMobile()) document.querySelector('.sidebar').classList.add('slide-out');

  await loadHistory(partnerUsername);
  stopPolling();
  pollTimer = setInterval(pollNewMessages, 2000);
  document.getElementById('message-input').focus();
}

async function loadHistory(partnerUsername) {
  const msgList = document.getElementById('messages-list');
  msgList.innerHTML = '<div class="user-list-placeholder" style="padding:2rem">Loading...</div>';
  lastMessageCount = 0;
  try {
    const res = await fetch(`${API.HISTORY}?with=${encodeURIComponent(partnerUsername)}`, { headers: authHeaders() });
    if (!res.ok) throw new Error('Failed');
    const msgs = await res.json();
    msgList.innerHTML = '';
    let lastDate = null;
    msgs.forEach(msg => {
      const msgDate = formatDateLabel(msg.timestamp);
      if (msgDate !== lastDate) { msgList.appendChild(buildDateDivider(msgDate)); lastDate = msgDate; }
      msgList.appendChild(buildBubble(msg));
    });
    lastMessageCount = msgs.length;
    scrollToBottom();
  } catch (err) {
    msgList.innerHTML = '<div class="user-list-placeholder" style="padding:2rem">Failed to load messages.</div>';
  }
}

async function pollNewMessages() {
  if (!currentPartner) return;
  try {
    const res = await fetch(`${API.HISTORY}?with=${encodeURIComponent(currentPartner)}`, { headers: authHeaders() });
    if (!res.ok) return;
    const msgs = await res.json();
    if (msgs.length > lastMessageCount) {
      const newMsgs = msgs.slice(lastMessageCount);
      const msgList = document.getElementById('messages-list');
      newMsgs.forEach(msg => {
        msgList.appendChild(buildBubble(msg));
        if (msg.sender !== username) {
          showPopupNotification(msg.sender, msg.content || '📎 File');
          bringUserToTop(msg.sender);
        }
      });
      lastMessageCount = msgs.length;
      scrollToBottom();
      document.getElementById('typing-indicator').classList.add('hidden');
      clearAiResponseTimer(); // ✅ FIX 3: Clear AI timer when response arrives via polling
    }
  } catch (err) { console.error('Poll error:', err); }
}

function stopPolling() { if (pollTimer) { clearInterval(pollTimer); pollTimer = null; } }

function connectWebSocket() {
  const socket = new SockJS('/chat');
  stompClient = Stomp.over(socket);
  stompClient.debug = null;
  stompClient.connect({ Authorization: `Bearer ${token}` }, onWsConnected, onWsError);
}

function onWsConnected() {
  clearTimeout(reconnectTimer);
  stompClient.subscribe(`/user/${username}/queue/messages`, (frame) => onMessageReceived(JSON.parse(frame.body)));
  stompClient.subscribe('/topic/status', (frame) => updateUserStatus(JSON.parse(frame.body)));
  stompClient.send('/app/user.connect', {}, '{}');
}

function onWsError(err) {
  reconnectTimer = setTimeout(connectWebSocket, RECONNECT_DELAY_MS);
}

function onMessageReceived(msg) {
  const isFromCurrentPartner = msg.sender === currentPartner || (msg.sender === AI_BOT && currentPartner === AI_BOT);

  // ✅ FIX 3: Hide typing and clear timer when AI responds
  if (msg.isAiResponse) {
    document.getElementById('typing-indicator').classList.add('hidden');
    clearAiResponseTimer();
  }

  if (isFromCurrentPartner) {
    document.getElementById('messages-list').appendChild(buildBubble(msg));
    lastMessageCount++;
    scrollToBottom();
  }
  if (msg.sender !== username) {
    showPopupNotification(msg.sender, msg.content || '📎 File');
    bringUserToTop(msg.sender);
  }
}

function sendMessage() {
  const input   = document.getElementById('message-input');
  const content = input.value.trim();
  if (!currentPartner || !stompClient?.connected) return;
  if (!content && !pendingFile) return;

  const msgList = document.getElementById('messages-list');

  if (pendingFile) {
    const payload = {
      receiver: currentPartner,
      content: `[${pendingFile.type}: ${pendingFile.name}]`,
      messageType: pendingFile.type,
      fileData: pendingFile.base64,
      fileName: pendingFile.name,
      fileSize: pendingFile.size
    };
    // ✅ FIX 2: Show proper file bubble immediately for the sender
    msgList.appendChild(buildBubble({
      sender: username, content: payload.content,
      messageType: pendingFile.type, fileData: pendingFile.base64,
      fileName: pendingFile.name, fileSize: pendingFile.size,
      timestamp: new Date().toISOString()
    }));
    lastMessageCount++;
    scrollToBottom();
    stompClient.send('/app/sendMessage', {}, JSON.stringify(payload));
    cancelFile();
  }

  if (content) {
    const payload = { receiver: currentPartner, content, messageType: 'TEXT' };
    msgList.appendChild(buildBubble({ sender: username, content, messageType: 'TEXT', timestamp: new Date().toISOString() }));
    lastMessageCount++;
    scrollToBottom();
    stompClient.send('/app/sendMessage', {}, JSON.stringify(payload));
    if (currentPartner === AI_BOT) showTypingIndicator();
  }

  input.value = '';
  autoResizeTextarea(input);
}

function showTypingIndicator() {
  const ti = document.getElementById('typing-indicator');
  ti.classList.remove('hidden');
  scrollToBottom();
  clearTimeout(typingTimer);
  typingTimer = setTimeout(() => ti.classList.add('hidden'), 20000);
  startAiResponseTimer(); // ✅ FIX 3: Start timeout guard
}

// ✅ FIX 3: Show error bubble if AI does not respond within 30 seconds
function startAiResponseTimer() {
  clearAiResponseTimer();
  aiResponseTimer = setTimeout(() => {
    document.getElementById('typing-indicator').classList.add('hidden');
    if (currentPartner === AI_BOT) {
      const msgList = document.getElementById('messages-list');
      const errBubble = document.createElement('div');
      errBubble.className = 'message-bubble incoming ai-msg';
      errBubble.innerHTML = `⚠️ AI_BOT did not respond. Check your Groq API key or try again.<span class="msg-timestamp">${formatTime(new Date().toISOString())}</span>`;
      msgList.appendChild(errBubble);
      scrollToBottom();
    }
  }, 30000);
}

function clearAiResponseTimer() {
  if (aiResponseTimer) { clearTimeout(aiResponseTimer); aiResponseTimer = null; }
}

// ✅ FIX 1: Real-time status update for sidebar + chat header
function updateUserStatus({ username: u, online }) {
  userStatusMap[u] = { online };

  const item = document.querySelector(`.user-item[data-username="${CSS.escape(u)}"]`);
  if (item) {
    item.querySelector('.status-pip')?.classList.toggle('online', online);
    const txt = item.querySelector('.user-status-text');
    if (txt) txt.textContent = online ? 'Online' : 'Offline';

    // Reorder: online users near top, offline near bottom
    if (u !== AI_BOT) {
      const list = document.getElementById('user-list');
      const aiBotItem = list.querySelector('.user-item[data-username="AI_BOT"]');
      if (online) {
        const insertAfter = aiBotItem ? aiBotItem.nextSibling : list.firstChild;
        list.insertBefore(item, insertAfter);
      } else {
        list.appendChild(item);
      }
    }
  }

  // Update chat header if currently chatting with this user
  if (u === currentPartner) {
    const statusEl = document.getElementById('chat-partner-status');
    statusEl.textContent = online ? 'Online' : 'Offline';
    statusEl.className   = `chat-header-status ${online ? 'online' : ''}`;
  }
}

// ✅ FIX 2: Proper rendering for IMAGE, file types, and missing fileData
function buildBubble(msg) {
  const isOwn = msg.sender === username;
  const div   = document.createElement('div');
  div.className = `message-bubble ${isOwn ? 'outgoing' : 'incoming'}${msg.isAiResponse ? ' ai-msg' : ''}`;
  const timeLabel = formatTime(msg.timestamp);
  const type = msg.messageType || 'TEXT';

  if (type === 'IMAGE' && msg.fileData) {
    div.innerHTML = `<img src="${msg.fileData}" class="chat-image" onclick="openImageFull(this.src)" alt="image"/><span class="msg-timestamp">${timeLabel}</span>`;

  } else if (type !== 'TEXT' && msg.fileData) {
    const icons = { PDF: '📄', WORD: '📝', EXCEL: '📊', POWERPOINT: '📑', TXT: '🗒️' };
    const icon  = icons[type] || '📎';
    const size  = msg.fileSize ? formatFileSize(msg.fileSize) : '';
    div.innerHTML = `
      <div class="file-bubble">
        <span class="file-bubble-icon">${icon}</span>
        <div class="file-bubble-info">
          <span class="file-bubble-name">${escapeHtml(msg.fileName || 'File')}</span>
          <span class="file-bubble-size">${size} · Tap to download</span>
        </div>
        <span class="file-bubble-dl">⬇</span>
      </div>
      <span class="msg-timestamp">${timeLabel}</span>`;
    // Attach download click safely via JS (avoids inline escaping bugs)
    const fileDataUrl = msg.fileData;
    const fileName    = msg.fileName || 'file';
    div.querySelector('.file-bubble').addEventListener('click', () => downloadFile(fileDataUrl, fileName));

  } else if (type !== 'TEXT' && !msg.fileData) {
    // File message but data not available (e.g. large file stripped)
    const icons = { PDF: '📄', WORD: '📝', EXCEL: '📊', POWERPOINT: '📑', TXT: '🗒️', IMAGE: '🖼️' };
    const icon  = icons[type] || '📎';
    div.innerHTML = `
      <div class="file-bubble file-bubble-unavailable">
        <span class="file-bubble-icon">${icon}</span>
        <div class="file-bubble-info">
          <span class="file-bubble-name">${escapeHtml(msg.fileName || 'File')}</span>
          <span class="file-bubble-size">File unavailable for preview</span>
        </div>
      </div>
      <span class="msg-timestamp">${timeLabel}</span>`;

  } else {
    const content = escapeHtml(msg.content || '')
      .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
      .replace(/\*(.*?)\*/g, '<em>$1</em>')
      .replace(/\n/g, '<br>');
    div.innerHTML = `${content}<span class="msg-timestamp">${timeLabel}</span>`;
  }
  return div;
}

function openImageFull(src) {
  const overlay = document.createElement('div');
  overlay.style.cssText = 'position:fixed;inset:0;background:rgba(0,0,0,0.92);display:flex;align-items:center;justify-content:center;z-index:9999;cursor:zoom-out;';
  overlay.innerHTML = `<img src="${src}" style="max-width:92vw;max-height:92vh;border-radius:10px;"/>`;
  overlay.addEventListener('click', () => document.body.removeChild(overlay));
  document.body.appendChild(overlay);
}

function downloadFile(dataUrl, fileName) {
  if (!dataUrl) { alert('File data not available.'); return; }
  const a = document.createElement('a');
  a.href = dataUrl;
  a.download = fileName;
  a.click();
}

function buildDateDivider(label) {
  const div = document.createElement('div');
  div.className = 'date-divider';
  div.innerHTML = `<span>${label}</span>`;
  return div;
}

function scrollToBottom() {
  const c = document.getElementById('messages-container');
  requestAnimationFrame(() => { c.scrollTop = c.scrollHeight; });
}

function autoResizeTextarea(el) {
  el.style.height = 'auto';
  el.style.height = Math.min(el.scrollHeight, 120) + 'px';
}

function escapeHtml(str) {
  if (!str) return '';
  const d = document.createElement('div');
  d.appendChild(document.createTextNode(str));
  return d.innerHTML;
}

function formatTime(timestamp) {
  if (!timestamp) return '';
  return new Date(timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function formatDateLabel(timestamp) {
  if (!timestamp) return 'Unknown';
  const d = new Date(timestamp), today = new Date(), yest = new Date();
  yest.setDate(today.getDate() - 1);
  if (d.toDateString() === today.toDateString()) return 'Today';
  if (d.toDateString() === yest.toDateString())  return 'Yesterday';
  return d.toLocaleDateString([], { day: 'numeric', month: 'long', year: 'numeric' });
}

function formatFileSize(bytes) {
  if (!bytes) return '';
  if (bytes < 1024) return bytes + ' B';
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
}

function showPopupNotification(sender, message) {
  const existing = document.querySelector(`.popup-notif[data-sender="${sender}"]`);
  if (existing) existing.remove();
  const popup = document.createElement('div');
  popup.className = 'popup-notif';
  popup.dataset.sender = sender;
  const preview = message.length > 50 ? message.substring(0, 50) + '...' : message;
  const initial = sender.charAt(0).toUpperCase();
  const isBot   = sender === AI_BOT;
  popup.innerHTML = `
    <div class="popup-avatar">${initial}</div>
    <div class="popup-body">
      <div class="popup-sender">${escapeHtml(sender)}${isBot ? ' 🤖' : ''}</div>
      <div class="popup-msg">${escapeHtml(preview)}</div>
    </div>
    <button class="popup-close" onclick="this.parentElement.remove()">✕</button>
  `;
  popup.addEventListener('click', (e) => {
    if (e.target.classList.contains('popup-close')) return;
    openChat(sender);
    popup.remove();
  });
  document.body.appendChild(popup);
  setTimeout(() => { if (popup.parentElement) popup.remove(); }, 4000);
  if (document.hidden && Notification.permission === 'granted') {
    new Notification(`New message from ${sender}`, { body: preview, icon: '/images/logo.svg' });
  }
}

function bringUserToTop(senderUsername) {
  const list = document.getElementById('user-list');
  const item = list.querySelector(`.user-item[data-username="${CSS.escape(senderUsername)}"]`);
  if (item && list.firstChild !== item) list.insertBefore(item, list.firstChild);
}

function clearSession() {
  localStorage.removeItem('jwt_token');
  localStorage.removeItem('username');
  localStorage.removeItem('user_email');
  stopPolling();
  clearAiResponseTimer();
  if (stompClient?.connected) {
    stompClient.send('/app/user.disconnect', {}, '{}');
    stompClient.disconnect();
  }
  window.location.href = '/login.html';
}

window.addEventListener('beforeunload', () => {
  stopPolling();
  clearAiResponseTimer();
  if (stompClient?.connected) stompClient.send('/app/user.disconnect', {}, '{}');
});
