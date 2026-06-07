<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell chat-shell">
    <div class="chat-app" id="chatApp">
        <aside class="chat-sidebar chat-sidebar--wechat">
            <div class="chat-sidebar__topbar">
                <div class="chat-sidebar__identity">
                    <div class="avatar" id="userAvatar"><c:choose><c:when test="${not empty user.displayName}">${user.displayName.charAt(0)}</c:when><c:otherwise>?</c:otherwise></c:choose></div>
                    <div class="chat-sidebar__identity-text">
                        <strong id="userDisplayName">${user.displayName}</strong>
                        <span>${user.isAdmin ? '管理员账号' : '团队成员'}</span>
                    </div>
                </div>
                <div class="chat-sidebar__toolbar">
                    <button class="button secondary" style="padding:8px 12px;font-size:0.82rem" id="newActionBtn">+</button>
                </div>
            </div>

            <div class="chat-sidebar__body">
                <div id="quickActions" style="display:none;margin-bottom:12px">
                    <div style="background:var(--surface-2);border:1px solid rgba(255,255,255,0.5);border-radius:20px;padding:14px;display:grid;gap:10px">
                        <button class="button secondary" style="font-size:0.82rem;padding:8px 14px" id="friendManageBtn">好友管理</button>
                        <button class="button secondary" style="font-size:0.82rem;padding:8px 14px" id="createGroupBtn">创建群组</button>
                        <c:if test="${not user.isAdmin}">
                        <p style="font-size:0.75rem;color:var(--text-soft);margin:0">提示：仅管理员可创建公开群组</p>
                        </c:if>
                    </div>
                </div>

                <div id="friendRequestBanner" style="display:none;margin-bottom:8px;padding:8px 12px;background:var(--surface-2);border:1px solid var(--cool);border-radius:12px;cursor:pointer" onclick="showFriendRequests()">
                    <span style="font-size:0.85rem;color:var(--cool)" id="friendRequestCount"></span>
                </div>

                <div class="chat-sidebar__section" style="margin-bottom:4px">
                    <button class="chat-sidebar__section-toggle" id="publicGroupToggle" style="display:flex;align-items:center;justify-content:space-between;width:100%;padding:8px 12px;background:var(--surface-2);border:1px solid var(--border);border-radius:10px;cursor:pointer;color:var(--text-main);font-size:0.85rem;font-weight:600">
                        <span>公开群组</span>
                        <span id="publicGroupArrow" style="transition:transform 0.2s">▶</span>
                    </button>
                    <div id="publicGroupList" style="display:none;padding:4px 0"></div>
                </div>

                <div class="chat-sidebar__conversation-list" id="conversationList">
                    <div class="chat-sidebar__hint">正在同步会话列表...</div>
                </div>
            </div>

            <div class="chat-sidebar__footer chat-sidebar__footer--simple">
                <a href="/settings" class="button secondary" style="font-size:0.82rem;padding:6px 12px;text-decoration:none">设置</a>
                <c:if test="${user.isAdmin}">
                    <a href="/admin" class="button secondary" style="font-size:0.82rem;padding:6px 12px;text-decoration:none">后台</a>
                </c:if>
                <button class="button secondary" style="font-size:0.82rem;padding:6px 12px" id="logoutBtn">退出</button>
            </div>
        </aside>

        <main class="chat-stage">
            <header class="chat-stage__header">
                <div class="chat-stage__header-main">
                    <h1 id="roomTitle">选择一个会话</h1>
                    <p id="roomSubtitle"></p>
                </div>
                <div class="chat-stage__status" style="display:flex;align-items:center;gap:10px">
                    <button class="button secondary" style="font-size:0.82rem;padding:6px 12px;display:none" id="exportMessagesBtn">导出</button>
                    <button class="button secondary" style="font-size:0.82rem;padding:6px 12px;display:none" id="searchMessagesBtn">搜索</button>
                    <button class="button secondary" style="font-size:0.82rem;padding:6px 12px;display:none" id="membersBtn">成员</button>
                    <button class="button secondary" style="font-size:0.82rem;padding:6px 12px;display:none" id="groupSettingsBtn">设置</button>
                    <span id="wsStatus" style="font-size:0.78rem;color:var(--text-soft)">未连接</span>
                </div>
            </header>

            <div class="chat-stage__workspace" style="display:flex;position:relative">
                <div class="chat-stage__chat-pane" style="flex:1;min-width:0">
                    <section class="chat-stream" id="messageStream">
                        <div class="chat-stream__inner" id="messageList">
                            <div class="chat-empty">从左侧会话列表中选择一个联系人或群组。</div>
                        </div>
                    </section>

                    <footer class="chat-composer-shell">
                        <div id="attachmentPreview" style="display:none" class="chat-composer__attachment">
                            <span id="attachmentName" style="font-size:0.82rem"></span>
                            <button class="button secondary" style="font-size:0.78rem;padding:4px 10px" id="clearAttachmentBtn">移除</button>
                        </div>
                        <p class="error-text" id="chatError" style="display:none"></p>
                        <div class="chat-composer">
                            <div class="chat-composer__field">
                                <input type="file" id="fileInput" accept="image/*" style="display:none" />
                                <button class="button secondary" style="padding:8px" id="attachBtn" title="发送图片">🖼</button>
                                <textarea id="composerInput" rows="1" placeholder="输入消息，Enter 发送" style="border:none;background:transparent;resize:none;outline:none;width:100%;padding:10px 0;font-size:0.92rem;line-height:1.55;max-height:220px;color:#fff"></textarea>
                                <button class="button secondary" style="padding:8px" id="voiceBtn" title="点击录音">🎤</button>
                                <button class="button" style="padding:8px" id="sendBtn">▶</button>
                            </div>
                        </div>
                    </footer>
                </div>

                <aside id="memberPanel" style="display:none;width:280px;border-left:1px solid var(--border);background:var(--surface-1);overflow-y:auto;flex-shrink:0">
                    <div style="padding:16px;border-bottom:1px solid var(--border);display:flex;align-items:center;justify-content:space-between">
                        <h3 style="margin:0;font-size:1rem" id="memberPanelTitle">群组成员</h3>
                        <button class="button secondary" style="font-size:0.78rem;padding:4px 8px" onclick="closeMemberPanel()">✕</button>
                    </div>
                    <div id="memberPanelActions" style="padding:12px 16px;border-bottom:1px solid var(--border);display:none">
                        <button class="button secondary" style="font-size:0.82rem;padding:6px 12px;width:100%" id="inviteMemberBtn">邀请好友加入</button>
                    </div>
                    <div id="memberList" style="padding:8px 0"></div>
                </aside>
            </div>
        </main>
    </div>
</div>

<div id="modal" style="display:none;position:fixed;inset:0;background:rgba(0,0,0,0.6);z-index:100;align-items:center;justify-content:center">
    <div style="background:var(--surface-1);border:1px solid var(--border);border-radius:16px;padding:24px;max-width:420px;width:90%;max-height:80vh;overflow-y:auto" id="modalContent"></div>
</div>

<script>
var API = '/api';
var TOKEN = localStorage.getItem('token') || '';
var SESSION = JSON.parse(localStorage.getItem('session') || '{}');
var CURRENT_USER_ID = SESSION.userId;
var IS_ADMIN = SESSION.isAdmin;

if (!TOKEN || !CURRENT_USER_ID) {
    localStorage.removeItem('token');
    localStorage.removeItem('session');
    window.location.href = '/login';
}

var ws = null;
var activeRoom = null;
var conversations = [];
var pendingAttachment = null;
var friendList = [];
var friendRequestList = [];
var cachedMembers = [];
var publicChannels = [];
var publicGroupExpanded = false;
var mediaRecorder = null;
var audioChunks = [];
var voiceRecording = false;
var voiceStream = null;
var currentMessages = [];

function authHeaders() {
    return { 'Authorization': 'Bearer ' + TOKEN, 'Content-Type': 'application/json' };
}

function apiFetch(path, opts) {
    opts = opts || {};
    return fetch(API + path, Object.assign({}, opts, { headers: Object.assign({}, authHeaders(), opts.headers || {}) }))
        .then(function(res) {
            if (res.status === 401) { window.location.href = '/login'; return null; }
            return res.json().then(function(data) { return { ok: res.ok, status: res.status, data: data }; });
        });
}

function loadBootstrap() {
    return apiFetch('/bootstrap').then(function(result) {
        if (!result) return;
        var data = result.data;
        conversations = [];
        friendList = data.friends || [];
        friendRequestList = data.friendRequests || [];
        publicChannels = data.publicChannels || [];

        updateFriendRequestBanner();
        renderPublicGroups();

        (data.channels || []).forEach(function(ch) {
            conversations.push({
                key: ch.kind + ':' + ch.id, id: ch.id, kind: ch.kind,
                title: ch.name, subtitle: ch.description || (ch.memberCount + ' 位成员'),
                avatarUrl: ch.avatarUrl, fallback: ch.name.charAt(0).toUpperCase(),
                lastMessageAt: ch.lastMessageAt, myRole: ch.myRole, canManage: ch.canManage
            });
        });
        (data.dms || []).forEach(function(dm) {
            conversations.push({
                key: 'dm:' + dm.id, id: dm.id, kind: 'dm',
                title: dm.otherUser ? dm.otherUser.displayName : '私信',
                subtitle: dm.otherUser ? '@' + dm.otherUser.username : '',
                avatarUrl: dm.otherUser ? dm.otherUser.avatarUrl : '',
                fallback: dm.otherUser ? dm.otherUser.displayName.charAt(0) : 'D',
                lastMessageAt: dm.lastMessageAt,
                otherUserId: dm.otherUser ? dm.otherUser.id : null
            });
        });

        renderConversations();
    });
}

function updateFriendRequestBanner() {
    var banner = document.getElementById('friendRequestBanner');
    var count = document.getElementById('friendRequestCount');
    if (friendRequestList.length > 0) {
        count.textContent = friendRequestList.length + ' 条好友请求待处理';
        banner.style.display = 'block';
    } else {
        banner.style.display = 'none';
    }
}

function renderPublicGroups() {
    var list = document.getElementById('publicGroupList');
    if (!publicChannels.length) {
        list.innerHTML = '<div style="padding:8px 12px;font-size:0.82rem;color:var(--text-soft)">暂无公开群组</div>';
        return;
    }
    list.innerHTML = publicChannels.map(function(ch) {
        var isMember = ch.isMember;
        var badge = isMember ? '<span style="font-size:0.7rem;color:var(--cool);margin-left:4px">已加入</span>' : '<span style="font-size:0.7rem;color:var(--text-soft);margin-left:4px">' + ch.memberCount + '人</span>';
        return '<button type="button" class="chat-list-item" style="padding:8px 12px" onclick="handlePublicGroup(' + ch.id + ', ' + isMember + ')" title="' + (isMember ? '进入群组' : '点击加入') + '">' +
            '<div class="avatar" style="width:28px;height:28px;font-size:0.72rem;display:flex;align-items:center;justify-content:center;font-weight:700">' + escHtml(ch.name.charAt(0).toUpperCase()) + '</div>' +
            '<div class="chat-list-item__body" style="min-width:0"><div class="chat-list-item__head"><strong style="font-size:0.85rem">' + escHtml(ch.name) + '</strong>' + badge + '</div></div>' +
        '</button>';
    }).join('');
}

function handlePublicGroup(channelId, isMember) {
    if (isMember) {
        openConversation('public:' + channelId);
    } else {
        apiFetch('/channels/' + channelId + '/join', { method: 'POST' }).then(function(result) {
            if (!result || !result.ok) { showError(result ? result.data.error : '加入失败'); return; }
            loadBootstrap().then(function() { openConversation('public:' + channelId); });
        });
    }
}

function renderConversations() {
    var list = document.getElementById('conversationList');
    if (!conversations.length) { list.innerHTML = '<div class="chat-sidebar__hint">暂无会话</div>'; return; }
    list.innerHTML = conversations.map(function(item) {
        var activeClass = activeRoom && activeRoom.key === item.key ? ' chat-list-item--active' : '';
        var roleTag = '';
        if (item.myRole === 'owner') roleTag = '<span style="font-size:0.68rem;background:var(--cool);color:#fff;padding:1px 5px;border-radius:3px;margin-left:4px">群主</span>';
        else if (item.myRole === 'admin') roleTag = '<span style="font-size:0.68rem;background:var(--accent);color:#fff;padding:1px 5px;border-radius:3px;margin-left:4px">管理</span>';
        return '<button type="button" class="chat-list-item' + activeClass + '" data-key="' + item.key + '" onclick="openConversation(\'' + item.key + '\')">' +
            '<div class="avatar" style="display:flex;align-items:center;justify-content:center;font-weight:700;font-size:0.88rem">' + escHtml(item.fallback) + '</div>' +
            '<div class="chat-list-item__body">' +
                '<div class="chat-list-item__head"><strong>' + escHtml(item.title) + '</strong>' + roleTag + '<span>' + formatTime(item.lastMessageAt) + '</span></div>' +
                '<div class="chat-list-item__desc">' + escHtml(item.subtitle) + '</div>' +
            '</div></button>';
    }).join('');
}

function openConversation(key) {
    var item = conversations.find(function(c) { return c.key === key; });
    if (!item) return;
    activeRoom = item;
    currentMessages = [];
    document.getElementById('roomTitle').textContent = item.title;
    document.getElementById('roomSubtitle').textContent = item.subtitle;

    var membersBtn = document.getElementById('membersBtn');
    var groupSettingsBtn = document.getElementById('groupSettingsBtn');
    document.getElementById('exportMessagesBtn').style.display = 'inline-flex';
    document.getElementById('searchMessagesBtn').style.display = 'inline-flex';
    if (item.kind !== 'dm') {
        membersBtn.style.display = 'inline-flex';
        var canManage = item.canManage || item.myRole === 'owner' || item.myRole === 'admin';
        groupSettingsBtn.style.display = canManage ? 'inline-flex' : 'none';
    } else {
        membersBtn.style.display = 'none';
        groupSettingsBtn.style.display = 'none';
        closeMemberPanel();
    }

    renderConversations();
    loadMessages();
    connectSocket();
}

function loadMessages() {
    if (!activeRoom) return;
    var kind = activeRoom.kind === 'public' ? 'public' : activeRoom.kind;
    apiFetch('/messages?kind=' + kind + '&roomId=' + activeRoom.id + '&limit=50').then(function(result) {
        if (!result) return;
        var data = result.data;
        currentMessages = data.messages || [];
        var list = document.getElementById('messageList');
        list.innerHTML = currentMessages.map(renderMessage).join('');
        scrollToBottom();
    });
}

function getAttachmentFileName(attachment) {
    if (!attachment) return '';
    if (attachment.name) return attachment.name;
    if (attachment.url) {
        var cleanUrl = attachment.url.split('?')[0];
        var parts = cleanUrl.split('/');
        return decodeURIComponent(parts[parts.length - 1] || '');
    }
    if (attachment.key) {
        var keyParts = attachment.key.split('/');
        return keyParts[keyParts.length - 1] || attachment.key;
    }
    return '';
}

function buildExportMessage(msg) {
    var sender = msg.sender || {};
    var item = {
        id: msg.id,
        publisherId: sender.id || null,
        publisherNickname: sender.displayName || '系统',
        publishedAt: msg.createdAt || '',
        content: msg.content || ''
    };
    if (msg.attachment) {
        item.attachmentFileName = getAttachmentFileName(msg.attachment);
    }
    return item;
}

function exportCurrentMessages() {
    if (!activeRoom) { showError('请先选择一个会话'); return; }
    var exportRoom = activeRoom;
    var exportBtn = document.getElementById('exportMessagesBtn');
    exportBtn.disabled = true;
    exportBtn.textContent = '导出中';
    fetchAllMessagesForRoom(exportRoom).then(function(messages) {
        var data = {
            room: {
                id: exportRoom.id,
                kind: exportRoom.kind,
                title: exportRoom.title
            },
            exportedAt: new Date().toISOString(),
            messages: messages.map(buildExportMessage)
        };
        var json = JSON.stringify(data, null, 2);
        var blob = new Blob([json], { type: 'application/json;charset=utf-8' });
        var url = URL.createObjectURL(blob);
        var a = document.createElement('a');
        var safeTitle = (exportRoom.title || 'chat').replace(/[\\/:*?"<>|]+/g, '_');
        a.href = url;
        a.download = safeTitle + '_聊天记录.json';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    }).catch(function(err) {
        showError(err && err.message ? err.message : '导出失败');
    }).finally(function() {
        exportBtn.disabled = false;
        exportBtn.textContent = '导出';
    });
}

function fetchAllMessagesForRoom(room) {
    var kind = room.kind === 'public' ? 'public' : room.kind;
    var limit = 100;
    var before = null;
    var all = [];

    function loadPage() {
        var path = '/messages?kind=' + kind + '&roomId=' + room.id + '&limit=' + limit;
        if (before) path += '&before=' + before;
        return apiFetch(path).then(function(result) {
            if (!result) throw new Error('加载聊天记录失败');
            if (!result.ok) throw new Error(result.data && result.data.error ? result.data.error : '加载聊天记录失败');
            var messages = result.data.messages || [];
            if (!messages.length) return all;
            all = messages.concat(all);
            before = messages[0].id;
            if (messages.length < limit) return all;
            return loadPage();
        });
    }

    return loadPage();
}

function showMessageSearch() {
    if (!activeRoom) { showError('请先选择一个会话'); return; }
    showModal(
        '<h2 style="margin:0 0 16px">搜索聊天记录</h2>' +
        '<form id="messageSearchForm" style="display:flex;gap:8px;align-items:flex-end;margin-bottom:12px">' +
            '<label class="field" style="flex:1;margin:0"><span>关键词</span><input type="text" id="messageSearchKeyword" placeholder="输入聊天内容关键词" autocomplete="off" /></label>' +
            '<button class="button" type="submit" id="messageSearchSubmit">搜索</button>' +
        '</form>' +
        '<p class="muted" id="messageSearchHint" style="margin-bottom:12px">搜索范围：' + escHtml(activeRoom.title) + '</p>' +
        '<div id="messageSearchResults" style="display:grid;gap:8px"></div>'
    );
    setTimeout(function() { document.getElementById('messageSearchKeyword').focus(); }, 0);
    document.getElementById('messageSearchForm').addEventListener('submit', function(e) {
        e.preventDefault();
        runMessageSearch();
    });
}

function runMessageSearch() {
    if (!activeRoom) return;
    var keyword = document.getElementById('messageSearchKeyword').value.trim();
    var resultBox = document.getElementById('messageSearchResults');
    var submitBtn = document.getElementById('messageSearchSubmit');
    if (!keyword) {
        resultBox.innerHTML = '<p class="muted">请输入关键词后搜索。</p>';
        return;
    }
    var searchRoom = activeRoom;
    submitBtn.disabled = true;
    submitBtn.textContent = '搜索中';
    resultBox.innerHTML = '<p class="muted">正在搜索聊天记录...</p>';
    fetchAllMessagesForRoom(searchRoom).then(function(messages) {
        var kw = keyword.toLowerCase();
        var matches = messages.filter(function(msg) {
            return (msg.content || '').toLowerCase().indexOf(kw) >= 0;
        });
        if (!matches.length) {
            resultBox.innerHTML = '<p class="muted">没有找到匹配的聊天内容。</p>';
            return;
        }
        resultBox.innerHTML = '<p class="muted">找到 ' + matches.length + ' 条结果</p>' +
            matches.map(function(msg) { return renderSearchResult(msg, keyword); }).join('');
        window.__edgechatSearchMessages = messages;
    }).catch(function(err) {
        resultBox.innerHTML = '<p class="error-text">' + escHtml(err && err.message ? err.message : '搜索失败') + '</p>';
    }).finally(function() {
        submitBtn.disabled = false;
        submitBtn.textContent = '搜索';
    });
}

function renderSearchResult(msg, keyword) {
    var senderName = msg.sender ? msg.sender.displayName : '系统';
    var content = msg.content || '';
    return '<button type="button" class="chat-search-result" onclick="locateSearchMessage(' + msg.id + ')">' +
        '<div class="chat-search-result__head"><strong>' + escHtml(senderName) + '</strong><span>' + formatTime(msg.createdAt) + '</span></div>' +
        '<div class="chat-search-result__content">' + highlightKeyword(content, keyword) + '</div>' +
    '</button>';
}

function locateSearchMessage(messageId) {
    var messages = window.__edgechatSearchMessages || [];
    if (!messages.length) return;
    currentMessages = messages;
    document.getElementById('messageList').innerHTML = currentMessages.map(renderMessage).join('');
    hideModal();
    setTimeout(function() {
        var row = document.querySelector('[data-message-id="' + messageId + '"]');
        if (!row) return;
        row.scrollIntoView({ block: 'center' });
        row.classList.add('chat-bubble-row--located');
        setTimeout(function() { row.classList.remove('chat-bubble-row--located'); }, 3000);
    }, 0);
}

function renderMessage(msg) {
    var isOwn = msg.sender && msg.sender.id === CURRENT_USER_ID;
    var isSystem = !msg.sender;
    var senderLabel = isSystem ? '系统' : (msg.sender ? escHtml(msg.sender.displayName) + ' <span style="color:var(--text-soft);font-weight:400;font-size:0.78rem">#' + msg.sender.id + '</span>' : '未知');
    if (isOwn) senderLabel = '我 <span style="color:var(--text-soft);font-weight:400;font-size:0.78rem">#' + CURRENT_USER_ID + '</span>';
    var time = formatTime(msg.createdAt);
    var avatarHtml = !isOwn && !isSystem ? '<div class="avatar" style="width:32px;height:32px;font-size:0.72rem;display:flex;align-items:center;justify-content:center;font-weight:700">' + escHtml(msg.sender ? msg.sender.displayName.charAt(0) : '?') + '</div>' : '';
    var contentHtml = '';
    if (msg.content) contentHtml = '<p>' + escHtml(msg.content) + '</p>';
    if (msg.attachment) {
        if (msg.attachment.type && msg.attachment.type.startsWith('audio/')) {
            contentHtml += '<audio controls src="' + escHtml(msg.attachment.url) + '" style="max-width:260px;margin-top:4px"></audio>';
        } else if (msg.attachment.type && msg.attachment.type.startsWith('image/')) {
            contentHtml += '<a href="' + escHtml(msg.attachment.url) + '" target="_blank"><img src="' + escHtml(msg.attachment.url) + '" style="max-width:240px;max-height:180px;border-radius:8px;margin-top:4px;cursor:pointer" /></a>';
        } else {
            contentHtml += '<a href="' + escHtml(msg.attachment.url) + '" target="_blank" rel="noreferrer" class="chat-bubble__attachment">' + escHtml(msg.attachment.name) + '</a>';
        }
    }
    var systemClass = isSystem ? ' chat-bubble--system' : '';
    return '<article class="chat-bubble-row ' + (isOwn ? 'chat-bubble-row--own' : '') + (isSystem ? ' chat-bubble-row--system' : '') + '" data-message-id="' + msg.id + '">' +
        avatarHtml +
        '<div class="chat-bubble ' + (isOwn ? 'chat-bubble--own' : '') + systemClass + '">' +
            '<div class="chat-bubble__meta"><strong>' + senderLabel + '</strong><span>' + time + '</span></div>' +
            contentHtml +
        '</div></article>';
}

function connectSocket() {
    if (ws) { ws.close(); ws = null; }
    if (!activeRoom) return;
    var kind = activeRoom.kind === 'public' ? 'public' : activeRoom.kind;
    var proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
    ws = new WebSocket(proto + '//' + location.host + '/api/ws/' + kind + '/' + activeRoom.id + '?token=' + encodeURIComponent(TOKEN));
    ws.onopen = function() { document.getElementById('wsStatus').textContent = '实时已连接'; document.getElementById('wsStatus').style.color = 'var(--cool)'; };
    ws.onclose = function() { document.getElementById('wsStatus').textContent = '连接断开'; document.getElementById('wsStatus').style.color = 'var(--text-soft)'; };
    ws.onerror = function() { document.getElementById('wsStatus').textContent = '连接错误'; };
    ws.onmessage = function(e) {
        var data = JSON.parse(e.data);
        if (data.type === 'message') {
            currentMessages.push(data.message);
            document.getElementById('messageList').insertAdjacentHTML('beforeend', renderMessage(data.message));
            scrollToBottom();
        } else if (data.type === 'error') {
            showError(data.error);
        }
    };
}

function sendMessage() {
    if (!activeRoom) return;
    var input = document.getElementById('composerInput');
    var content = input.value.trim();
    if (!content && !pendingAttachment) return;
    input.value = '';
    if (ws && ws.readyState === WebSocket.OPEN) {
        var msg = { type: 'send', content: content };
        if (pendingAttachment) { msg.attachment = pendingAttachment; pendingAttachment = null; }
        ws.send(JSON.stringify(msg));
        document.getElementById('attachmentPreview').style.display = 'none';
    }
}

function showModal(html) {
    var modal = document.getElementById('modal');
    document.getElementById('modalContent').innerHTML = html;
    modal.style.display = 'flex';
}

function hideModal() {
    document.getElementById('modal').style.display = 'none';
}

document.getElementById('modal').addEventListener('click', function(e) {
    if (e.target === this) hideModal();
});

function showFriendManage(tab) {
    tab = tab || 'friends';
    var tabStyle = 'padding:8px 16px;cursor:pointer;border-radius:8px 8px 0 0;font-size:0.85rem;border:none;';
    var activeTab = tabStyle + 'background:var(--surface-2);color:var(--text-main);font-weight:600;';
    var inactiveTab = tabStyle + 'background:transparent;color:var(--text-soft);';

    var html = '<h2 style="margin:0 0 12px">好友管理</h2>' +
        '<div style="display:flex;gap:4px;margin-bottom:0;border-bottom:1px solid var(--border);flex-wrap:wrap">' +
            '<button onclick="showFriendManage(\'friends\')" style="' + (tab === 'friends' ? activeTab : inactiveTab) + '">我的好友</button>' +
            '<button onclick="showFriendManage(\'add\')" style="' + (tab === 'add' ? activeTab : inactiveTab) + '">添加好友</button>' +
            '<button onclick="showFriendManage(\'incoming\')" style="' + (tab === 'incoming' ? activeTab : inactiveTab) + '">收到请求' + (friendRequestList.length > 0 ? ' <span style="background:var(--cool);color:#fff;padding:1px 6px;border-radius:10px;font-size:0.72rem">' + friendRequestList.length + '</span>' : '') + '</button>' +
            '<button onclick="showFriendManage(\'outgoing\')" style="' + (tab === 'outgoing' ? activeTab : inactiveTab) + '">发出请求</button>' +
        '</div>' +
        '<div style="padding:12px 0;min-height:100px">';

    if (tab === 'friends') {
        if (friendList.length === 0) {
            html += '<p style="color:var(--text-soft);text-align:center;padding:20px 0">暂无好友，去添加好友吧</p>';
        } else {
            friendList.forEach(function(fr) {
                var other = fr.fromUser.id === CURRENT_USER_ID ? fr.toUser : fr.fromUser;
                html += '<div style="display:flex;align-items:center;gap:12px;padding:10px 0;border-bottom:1px solid var(--border)">' +
                    '<div class="avatar" style="width:36px;height:36px;display:flex;align-items:center;justify-content:center;font-weight:700;cursor:pointer" onclick="hideModal();openDmWith(' + other.id + ')">' + escHtml(other.displayName.charAt(0)) + '</div>' +
                    '<div style="flex:1;cursor:pointer" onclick="hideModal();openDmWith(' + other.id + ')">' +
                        '<strong>' + escHtml(other.displayName) + '</strong> <span style="color:var(--text-soft);font-size:0.82rem">@' + escHtml(other.username) + ' #' + other.id + '</span>' +
                    '</div>' +
                    '<button class="button secondary" style="font-size:0.78rem;padding:6px 10px;color:var(--danger)" onclick="doDeleteFriend(' + other.id + ')">删除</button>' +
                '</div>';
            });
        }
    } else if (tab === 'add') {
        html += '<p class="error-text" id="addFriendErr" style="display:none"></p>' +
            '<label class="field"><span>用户名</span><input type="text" id="friendUsername" placeholder="输入对方用户名" /></label>' +
            '<label class="field"><span>验证消息（可选）</span><input type="text" id="friendMessage" placeholder="我是..." /></label>' +
            '<div style="margin-top:12px"><button class="button" onclick="doAddFriend()">发送请求</button></div>';
    } else if (tab === 'incoming') {
        if (friendRequestList.length === 0) {
            html += '<p style="color:var(--text-soft);text-align:center;padding:20px 0">暂无待处理的好友请求</p>';
        } else {
            friendRequestList.forEach(function(fr) {
                html += '<div style="display:flex;align-items:center;gap:12px;padding:10px 0;border-bottom:1px solid var(--border)">' +
                    '<div class="avatar" style="width:36px;height:36px;display:flex;align-items:center;justify-content:center;font-weight:700">' + escHtml(fr.fromUser.displayName.charAt(0)) + '</div>' +
                    '<div style="flex:1"><strong>' + escHtml(fr.fromUser.displayName) + '</strong> <span style="color:var(--text-soft)">@' + escHtml(fr.fromUser.username) + '</span>' +
                    (fr.message ? '<p style="margin:4px 0 0;font-size:0.85rem;color:var(--text-soft)">' + escHtml(fr.message) + '</p>' : '') +
                    '</div>' +
                    '<button class="button" style="font-size:0.78rem;padding:6px 12px" onclick="doAcceptFriend(' + fr.id + ')">通过</button>' +
                    '<button class="button secondary" style="font-size:0.78rem;padding:6px 12px" onclick="doRejectFriend(' + fr.id + ')">拒绝</button>' +
                '</div>';
            });
        }
    } else if (tab === 'outgoing') {
        html += '<div id="outgoingList"><p style="color:var(--text-soft);text-align:center;padding:20px 0">加载中...</p></div>';
    }

    html += '</div><div style="margin-top:12px"><button class="button secondary" onclick="hideModal()">关闭</button></div>';
    showModal(html);

    if (tab === 'outgoing') {
        loadOutgoingRequests();
    }
}

function loadOutgoingRequests() {
    apiFetch('/friends/outgoing').then(function(result) {
        if (!result || !result.ok) return;
        var list = result.data.requests || [];
        var el = document.getElementById('outgoingList');
        if (!el) return;
        if (list.length === 0) {
            el.innerHTML = '<p style="color:var(--text-soft);text-align:center;padding:20px 0">暂无发出的好友请求</p>';
        } else {
            el.innerHTML = list.map(function(fr) {
                var statusLabel = fr.status === 'pending' ? '<span style="font-size:0.78rem;color:var(--accent)">待处理</span>'
                    : fr.status === 'accepted' ? '<span style="font-size:0.78rem;color:var(--cool)">已通过</span>'
                    : '<span style="font-size:0.78rem;color:var(--danger)">已拒绝</span>';
                return '<div style="display:flex;align-items:center;gap:12px;padding:10px 0;border-bottom:1px solid var(--border)">' +
                    '<div class="avatar" style="width:36px;height:36px;display:flex;align-items:center;justify-content:center;font-weight:700">' + escHtml(fr.toUser.displayName.charAt(0)) + '</div>' +
                    '<div style="flex:1"><strong>' + escHtml(fr.toUser.displayName) + '</strong> <span style="color:var(--text-soft)">@' + escHtml(fr.toUser.username) + '</span></div>' +
                    statusLabel +
                '</div>';
            }).join('');
        }
    });
}

function openDmWith(userId) {
    for (var i = 0; i < conversations.length; i++) {
        if (conversations[i].kind === 'dm' && conversations[i].otherUserId === userId) {
            openConversation(conversations[i].key);
            return;
        }
    }
    apiFetch('/dm/open', { method: 'POST', body: JSON.stringify({ userId: userId }) }).then(function(r2) {
        if (!r2 || !r2.ok) { showError('无法打开私聊: ' + (r2 ? r2.data.error : '请求失败')); return; }
        loadBootstrap().then(function() {
            var dmData = r2.data.dm || r2.data;
            if (dmData && dmData.id) {
                openConversation('dm:' + dmData.id);
            } else {
                for (var i = 0; i < conversations.length; i++) {
                    if (conversations[i].kind === 'dm' && conversations[i].otherUserId === userId) {
                        openConversation(conversations[i].key);
                        return;
                    }
                }
            }
        });
    });
}

function doAddFriend() {
    var username = document.getElementById('friendUsername').value.trim();
    if (!username) return;
    var message = document.getElementById('friendMessage') ? document.getElementById('friendMessage').value.trim() : '';
    apiFetch('/friends/request', { method: 'POST', body: JSON.stringify({ username: username, message: message }) }).then(function(result) {
        if (!result) return;
        if (!result.ok) { document.getElementById('addFriendErr').textContent = result.data.error; document.getElementById('addFriendErr').style.display = 'block'; return; }
        loadBootstrap().then(function() { showFriendManage('friends'); });
    });
}

function doDeleteFriend(userId) {
    apiFetch('/friends/' + userId, { method: 'DELETE' }).then(function(result) {
        if (!result || !result.ok) { showError(result ? result.data.error : '删除失败'); return; }
        loadBootstrap().then(function() { showFriendManage('friends'); });
    });
}

function showFriendRequests() {
    showFriendManage('incoming');
}

function doAcceptFriend(requestId) {
    apiFetch('/friends/request/' + requestId + '/accept', { method: 'POST' }).then(function(result) {
        if (!result || !result.ok) { showError(result ? result.data.error : '操作失败'); return; }
        loadBootstrap().then(function() { showFriendManage('incoming'); });
    });
}

function doRejectFriend(requestId) {
    apiFetch('/friends/request/' + requestId + '/reject', { method: 'POST' }).then(function(result) {
        if (!result || !result.ok) { showError(result ? result.data.error : '操作失败'); return; }
        loadBootstrap().then(function() { showFriendManage('incoming'); });
    });
}

function showCreateGroup() {
    var friendOptions = friendList.map(function(fr) {
        var other = fr.fromUser.id === CURRENT_USER_ID ? fr.toUser : fr.fromUser;
        return '<label style="display:flex;align-items:center;gap:8px;padding:6px 0;cursor:pointer">' +
            '<input type="checkbox" name="groupMembers" value="' + other.id + '" />' +
            '<span>' + escHtml(other.displayName) + ' (@' + escHtml(other.username) + ')</span></label>';
    }).join('');

    var kindOptions = IS_ADMIN ?
        '<label style="display:flex;align-items:center;gap:8px;padding:6px 0"><input type="radio" name="groupKind" value="public" /> 公开群组</label>' +
        '<label style="display:flex;align-items:center;gap:8px;padding:6px 0"><input type="radio" name="groupKind" value="private" checked /> 私有群组</label>'
        : '<p style="font-size:0.85rem;color:var(--text-soft)">仅管理员可创建公开群组，将创建私有群组</p>' +
          '<input type="hidden" name="groupKind" value="private" />';

    showModal(
        '<h2 style="margin:0 0 16px">创建群组</h2>' +
        '<p class="error-text" id="createGroupErr" style="display:none"></p>' +
        '<label class="field"><span>群组名称</span><input type="text" id="groupName" placeholder="输入群组名称" /></label>' +
        '<label class="field"><span>群组描述（可选）</span><input type="text" id="groupDesc" placeholder="群组简介" /></label>' +
        '<div style="margin:12px 0"><span style="font-size:0.9rem;font-weight:600">群组类型</span>' + kindOptions + '</div>' +
        (friendList.length > 0 ?
            '<div style="margin:12px 0"><span style="font-size:0.9rem;font-weight:600">邀请好友加入</span>' + friendOptions + '</div>' :
            '<p style="font-size:0.85rem;color:var(--text-soft)">暂无好友，先添加好友再邀请</p>') +
        '<div style="display:flex;gap:8px;margin-top:12px">' +
            '<button class="button" onclick="doCreateGroup()">创建</button>' +
            '<button class="button secondary" onclick="hideModal()">取消</button>' +
        '</div>'
    );
}

function doCreateGroup() {
    var name = document.getElementById('groupName').value.trim();
    if (!name) return;
    var desc = document.getElementById('groupDesc').value.trim();
    var kindRadio = document.querySelector('input[name="groupKind"]:checked');
    var kind = kindRadio ? kindRadio.value : 'private';
    var memberIds = [];
    document.querySelectorAll('input[name="groupMembers"]:checked').forEach(function(cb) {
        memberIds.push(parseInt(cb.value));
    });
    apiFetch('/channels', { method: 'POST', body: JSON.stringify({ name: name, kind: kind, description: desc, memberUserIds: memberIds }) }).then(function(result) {
        if (!result) return;
        if (!result.ok) { document.getElementById('createGroupErr').textContent = result.data.error; document.getElementById('createGroupErr').style.display = 'block'; return; }
        hideModal();
        if (result.data.channel) {
            loadBootstrap().then(function() { openConversation(result.data.channel.kind + ':' + result.data.channel.id); });
        }
    });
}

function showGroupSettings() {
    if (!activeRoom || activeRoom.kind === 'dm') return;
    apiFetch('/channels/' + activeRoom.id + '/members').then(function(result) {
        if (!result || !result.ok) return;
        var room = result.data.room || {};
        var html = '<h2 style="margin:0 0 16px">群组设置</h2>' +
            '<p class="error-text" id="groupSettingsErr" style="display:none"></p>' +
            '<label class="field"><span>群组名称</span><input type="text" id="editGroupName" value="' + escHtml(room.name) + '" /></label>' +
            '<div style="margin:12px 0">' +
                '<p style="font-size:0.85rem;color:var(--text-soft)">群组类型：' + (room.kind === 'public' ? '公开群组' : '私有群组') + '</p>' +
            '</div>' +
            '<div style="display:flex;gap:8px;margin-top:12px">' +
                '<button class="button" onclick="doUpdateGroup()">保存</button>' +
                '<button class="button secondary" style="color:var(--danger)" onclick="doDeleteGroup()">删除群组</button>' +
                '<button class="button secondary" onclick="hideModal()">取消</button>' +
            '</div>';
        showModal(html);
    });
}

function doUpdateGroup() {
    if (!activeRoom) return;
    var name = document.getElementById('editGroupName').value.trim();
    if (!name) return;
    apiFetch('/channels/' + activeRoom.id, { method: 'PATCH', body: JSON.stringify({ name: name }) }).then(function(result) {
        if (!result || !result.ok) { document.getElementById('groupSettingsErr').textContent = result.data.error; document.getElementById('groupSettingsErr').style.display = 'block'; return; }
        hideModal();
        loadBootstrap().then(function() { openConversation(activeRoom.key); });
    });
}

function doDeleteGroup() {
    if (!activeRoom) return;
    if (!confirm('确定要删除此群组吗？此操作不可恢复。')) return;
    apiFetch('/channels/' + activeRoom.id, { method: 'DELETE' }).then(function(result) {
        if (!result || !result.ok) { showError(result ? result.data.error : '删除失败'); return; }
        hideModal();
        activeRoom = null;
        document.getElementById('roomTitle').textContent = '选择一个会话';
        document.getElementById('roomSubtitle').textContent = '';
        document.getElementById('messageList').innerHTML = '<div class="chat-empty">从左侧会话列表中选择一个联系人或群组。</div>';
        document.getElementById('exportMessagesBtn').style.display = 'none';
        document.getElementById('searchMessagesBtn').style.display = 'none';
        currentMessages = [];
        closeMemberPanel();
        loadBootstrap();
    });
}

function roleLabel(role) {
    if (role === 'owner') return '<span style="font-size:0.72rem;background:var(--cool);color:#fff;padding:2px 6px;border-radius:4px;margin-left:6px">群主</span>';
    if (role === 'admin') return '<span style="font-size:0.72rem;background:var(--accent);color:#fff;padding:2px 6px;border-radius:4px;margin-left:6px">管理员</span>';
    return '';
}

function openMemberPanel() {
    if (!activeRoom || activeRoom.kind === 'dm') return;
    document.getElementById('memberPanel').style.display = 'block';
    loadMembers();
}

function closeMemberPanel() {
    document.getElementById('memberPanel').style.display = 'none';
}

function loadMembers() {
    if (!activeRoom) return;
    apiFetch('/channels/' + activeRoom.id + '/members').then(function(result) {
        if (!result || !result.ok) return;
        var data = result.data;
        cachedMembers = data.members || [];
        var room = data.room || {};

        var isOwnerOrAdmin = (room.myRole === 'owner' || room.myRole === 'admin') || IS_ADMIN;

        document.getElementById('memberPanelTitle').textContent = '群组成员 (' + cachedMembers.length + ')';
        document.getElementById('memberPanelActions').style.display = isOwnerOrAdmin ? 'block' : 'none';

        var html = '';
        cachedMembers.forEach(function(m) {
            var canOperate = isOwnerOrAdmin && m.role !== 'owner' && m.id !== CURRENT_USER_ID;
            html += '<div style="display:flex;align-items:center;gap:10px;padding:8px 16px">' +
                '<div class="avatar" style="width:32px;height:32px;font-size:0.72rem;display:flex;align-items:center;justify-content:center;font-weight:700;flex-shrink:0">' + escHtml(m.displayName.charAt(0)) + '</div>' +
                '<div style="flex:1;min-width:0">' +
                    '<div style="display:flex;align-items:center;gap:4px">' +
                        '<strong style="font-size:0.88rem">' + escHtml(m.displayName) + '</strong>' +
                        roleLabel(m.role) +
                    '</div>' +
                    '<span style="font-size:0.78rem;color:var(--text-soft)">@' + escHtml(m.username) + ' #' + m.id + '</span>' +
                '</div>';

            if (canOperate) {
                html += '<div style="display:flex;gap:4px;flex-shrink:0">';
                if (room.myRole === 'owner' || IS_ADMIN) {
                    if (m.role === 'member') {
                        html += '<button class="button secondary" style="font-size:0.7rem;padding:3px 8px" onclick="doSetAdmin(' + m.id + ')">设为管理</button>';
                    } else if (m.role === 'admin') {
                        html += '<button class="button secondary" style="font-size:0.7rem;padding:3px 8px" onclick="doUnsetAdmin(' + m.id + ')">取消管理</button>';
                    }
                }
                html += '<button class="button secondary" style="font-size:0.7rem;padding:3px 8px;color:var(--danger)" onclick="doRemoveMember(' + m.id + ')">移除</button>';
                html += '</div>';
            }

            html += '</div>';
        });

        document.getElementById('memberList').innerHTML = html;
    });
}

function doSetAdmin(userId) {
    if (!activeRoom) return;
    apiFetch('/channels/' + activeRoom.id + '/members/' + userId + '/role', { method: 'PATCH', body: JSON.stringify({ role: 'admin' }) }).then(function(result) {
        if (!result || !result.ok) { showError(result ? result.data.error : '操作失败'); return; }
        loadMembers();
    });
}

function doUnsetAdmin(userId) {
    if (!activeRoom) return;
    apiFetch('/channels/' + activeRoom.id + '/members/' + userId + '/role', { method: 'PATCH', body: JSON.stringify({ role: 'member' }) }).then(function(result) {
        if (!result || !result.ok) { showError(result ? result.data.error : '操作失败'); return; }
        loadMembers();
    });
}

function doRemoveMember(userId) {
    if (!activeRoom) return;
    apiFetch('/channels/' + activeRoom.id + '/members/' + userId, { method: 'DELETE' }).then(function(result) {
        if (!result || !result.ok) { showError(result ? result.data.error : '操作失败'); return; }
        loadMembers();
    });
}

function showInviteMember() {
    if (!activeRoom) return;
    var existingIds = cachedMembers.map(function(m) { return m.id; });
    var friendOptions = friendList.map(function(fr) {
        var other = fr.fromUser.id === CURRENT_USER_ID ? fr.toUser : fr.fromUser;
        if (existingIds.indexOf(other.id) >= 0) return '';
        return '<label style="display:flex;align-items:center;gap:8px;padding:6px 0;cursor:pointer">' +
            '<input type="checkbox" name="inviteMembers" value="' + other.id + '" />' +
            '<span>' + escHtml(other.displayName) + ' (@' + escHtml(other.username) + ')</span></label>';
    }).join('');

    if (!friendOptions) {
        friendOptions = '<p style="font-size:0.85rem;color:var(--text-soft)">所有好友已在群组中，或暂无好友</p>';
    }

    showModal(
        '<h2 style="margin:0 0 16px">邀请好友加入群组</h2>' +
        '<p class="error-text" id="inviteErr" style="display:none"></p>' +
        '<div style="margin:12px 0">' + friendOptions + '</div>' +
        '<div style="display:flex;gap:8px;margin-top:12px">' +
            '<button class="button" onclick="doInviteMember()">邀请</button>' +
            '<button class="button secondary" onclick="hideModal()">取消</button>' +
        '</div>'
    );
}

function doInviteMember() {
    if (!activeRoom) return;
    var memberIds = [];
    document.querySelectorAll('input[name="inviteMembers"]:checked').forEach(function(cb) {
        memberIds.push(parseInt(cb.value));
    });
    if (memberIds.length === 0) return;
    apiFetch('/channels/' + activeRoom.id + '/invite', { method: 'POST', body: JSON.stringify({ memberUserIds: memberIds }) }).then(function(result) {
        if (!result) return;
        if (!result.ok) { document.getElementById('inviteErr').textContent = result.data.error; document.getElementById('inviteErr').style.display = 'block'; return; }
        hideModal();
        loadMembers();
        loadBootstrap();
    });
}

function startVoiceRecording() {
    if (voiceRecording) return;
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
        var isSecure = location.protocol === 'https:' || location.hostname === 'localhost' || location.hostname === '127.0.0.1';
        showError(isSecure ? '浏览器不支持录音功能' : '录音需要 HTTPS 安全连接，请使用 https:// 访问或通过 localhost 访问');
        return;
    }
    console.log('[voice] requesting microphone...');
    navigator.mediaDevices.getUserMedia({ audio: true }).then(function(stream) {
        console.log('[voice] microphone access granted, tracks:', stream.getTracks().length);
        voiceStream = stream;
        audioChunks = [];
        var options = {};
        if (typeof MediaRecorder.isTypeSupported === 'function') {
            if (MediaRecorder.isTypeSupported('audio/webm;codecs=opus')) options.mimeType = 'audio/webm;codecs=opus';
            else if (MediaRecorder.isTypeSupported('audio/webm')) options.mimeType = 'audio/webm';
            else if (MediaRecorder.isTypeSupported('audio/ogg;codecs=opus')) options.mimeType = 'audio/ogg;codecs=opus';
        }
        try {
            mediaRecorder = new MediaRecorder(stream, options);
            console.log('[voice] MediaRecorder created, mimeType:', mediaRecorder.mimeType);
        } catch (e) {
            stream.getTracks().forEach(function(t) { t.stop(); });
            voiceStream = null;
            showError('浏览器不支持录音: ' + e.message);
            return;
        }
        mediaRecorder.ondataavailable = function(e) {
            if (e.data && e.data.size > 0) {
                audioChunks.push(e.data);
                console.log('[voice] data chunk, size:', e.data.size);
            }
        };
        mediaRecorder.onerror = function(e) {
            console.error('[voice] recorder error:', e.error);
            voiceRecording = false;
            voiceStream = null;
            stream.getTracks().forEach(function(t) { t.stop(); });
            document.getElementById('voiceBtn').style.background = '';
            document.getElementById('voiceBtn').textContent = '🎤';
            showError('录音出错: ' + (e.error ? e.error.message : '未知错误'));
        };
        mediaRecorder.onstop = function() {
            console.log('[voice] recording stopped, chunks:', audioChunks.length);
            voiceRecording = false;
            if (voiceStream) {
                voiceStream.getTracks().forEach(function(t) { t.stop(); });
                voiceStream = null;
            }
            document.getElementById('voiceBtn').style.background = '';
            document.getElementById('voiceBtn').textContent = '🎤';
            if (audioChunks.length === 0) {
                showError('录音数据为空');
                return;
            }
            var mimeType = mediaRecorder.mimeType || 'audio/webm';
            var blob = new Blob(audioChunks, { type: mimeType });
            console.log('[voice] blob created, size:', blob.size, 'type:', mimeType);
            var ext = mimeType.indexOf('ogg') >= 0 ? '.ogg' : '.webm';
            var fd = new FormData();
            fd.append('file', blob, 'voice_' + Date.now() + ext);
            fetch(API + '/upload', { method: 'POST', headers: { 'Authorization': 'Bearer ' + TOKEN }, body: fd })
                .then(function(res) { return res.json().then(function(d) { return { ok: res.ok, data: d }; }); })
                .then(function(result) {
                    if (!result.ok) { showError(result.data.error || '上传失败'); return; }
                    console.log('[voice] upload success, file:', result.data.file);
                    if (ws && ws.readyState === WebSocket.OPEN) {
                        ws.send(JSON.stringify({ type: 'send', content: '', attachment: result.data.file }));
                    } else {
                        showError('WebSocket 未连接，语音消息未发送');
                    }
                }).catch(function(err) { showError('语音上传失败: ' + (err.message || err)); });
        };
        mediaRecorder.start(1000);
        voiceRecording = true;
        document.getElementById('voiceBtn').style.background = 'var(--danger)';
        document.getElementById('voiceBtn').textContent = '⏹';
        console.log('[voice] recording started');
    }).catch(function(err) {
        console.error('[voice] getUserMedia error:', err);
        voiceRecording = false;
        voiceStream = null;
        var msg = '无法访问麦克风';
        if (err.name === 'NotAllowedError') msg = '麦克风权限被拒绝，请在浏览器设置中允许访问麦克风';
        else if (err.name === 'NotFoundError') msg = '未找到麦克风设备';
        else if (err.name === 'NotReadableError') msg = '麦克风被其他应用占用';
        else if (err.message) msg = msg + ': ' + err.message;
        showError(msg);
    });
}

function stopVoiceRecording() {
    if (mediaRecorder && mediaRecorder.state === 'recording') {
        mediaRecorder.stop();
    }
}

document.getElementById('voiceBtn').addEventListener('click', function() {
    if (!voiceRecording) {
        startVoiceRecording();
    } else {
        stopVoiceRecording();
    }
});

document.getElementById('sendBtn').addEventListener('click', sendMessage);
document.getElementById('composerInput').addEventListener('keydown', function(e) {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(); }
});

document.getElementById('attachBtn').addEventListener('click', function() { document.getElementById('fileInput').click(); });
document.getElementById('fileInput').addEventListener('change', function(e) {
    var file = e.target.files[0];
    if (!file) return;
    if (!file.type.startsWith('image/')) { showError('只能发送图片文件'); e.target.value = ''; return; }
    var fd = new FormData();
    fd.append('file', file);
    fetch(API + '/upload', { method: 'POST', headers: { 'Authorization': 'Bearer ' + TOKEN }, body: fd })
        .then(function(res) { return res.json().then(function(d) { return { ok: res.ok, data: d }; }); })
        .then(function(result) {
            if (!result.ok) { showError(result.data.error || '上传失败'); return; }
            pendingAttachment = result.data.file;
            document.getElementById('attachmentName').textContent = result.data.file.name;
            document.getElementById('attachmentPreview').style.display = 'flex';
        }).catch(function() { showError('上传失败'); });
    e.target.value = '';
});
document.getElementById('clearAttachmentBtn').addEventListener('click', function() {
    pendingAttachment = null;
    document.getElementById('attachmentPreview').style.display = 'none';
});



document.getElementById('logoutBtn').addEventListener('click', function() {
    fetch(API + '/auth/logout', { method: 'POST', headers: authHeaders() }).finally(function() {
        localStorage.removeItem('token');
        localStorage.removeItem('session');
        window.location.href = '/login';
    });
});

document.getElementById('newActionBtn').addEventListener('click', function() {
    var el = document.getElementById('quickActions');
    el.style.display = el.style.display === 'none' ? 'block' : 'none';
});

document.getElementById('friendManageBtn').addEventListener('click', function() {
    document.getElementById('quickActions').style.display = 'none';
    showFriendManage('friends');
});

document.getElementById('createGroupBtn').addEventListener('click', function() {
    document.getElementById('quickActions').style.display = 'none';
    showCreateGroup();
});

document.getElementById('publicGroupToggle').addEventListener('click', function() {
    publicGroupExpanded = !publicGroupExpanded;
    document.getElementById('publicGroupList').style.display = publicGroupExpanded ? 'block' : 'none';
    document.getElementById('publicGroupArrow').style.transform = publicGroupExpanded ? 'rotate(90deg)' : '';
});

document.getElementById('membersBtn').addEventListener('click', function() {
    var panel = document.getElementById('memberPanel');
    if (panel.style.display === 'none') {
        openMemberPanel();
    } else {
        closeMemberPanel();
    }
});

document.getElementById('groupSettingsBtn').addEventListener('click', function() {
    showGroupSettings();
});

document.getElementById('exportMessagesBtn').addEventListener('click', function() {
    exportCurrentMessages();
});

document.getElementById('searchMessagesBtn').addEventListener('click', function() {
    showMessageSearch();
});

document.getElementById('inviteMemberBtn').addEventListener('click', function() {
    showInviteMember();
});

function showError(msg) {
    var el = document.getElementById('chatError');
    el.textContent = msg; el.style.display = 'block';
    setTimeout(function() { el.style.display = 'none'; }, 5000);
}
function scrollToBottom() { var el = document.getElementById('messageStream'); el.scrollTop = el.scrollHeight; }
function escHtml(s) { var d = document.createElement('div'); d.textContent = s || ''; return d.innerHTML; }
function escRegExp(s) {
    var special = '.\\+*?[^]$(){}=!<>|:-';
    return String(s || '').split('').map(function(ch) {
        return special.indexOf(ch) >= 0 ? '\\' + ch : ch;
    }).join('');
}
function highlightKeyword(text, keyword) {
    var escaped = escHtml(text);
    if (!keyword) return escaped;
    return escaped.replace(new RegExp('(' + escRegExp(escHtml(keyword)) + ')', 'gi'), '<mark class="chat-search-mark">$1</mark>');
}
function formatTime(ts) {
    if (!ts) return '';
    var d = new Date(ts);
    var now = new Date();
    var hh = d.getHours().toString().padStart(2, '0');
    var mm = d.getMinutes().toString().padStart(2, '0');
    if (d.toDateString() === now.toDateString()) return hh + ':' + mm;
    return (d.getMonth()+1) + '/' + d.getDate() + ' ' + hh + ':' + mm;
}

loadBootstrap();
</script>
</body>
</html>
