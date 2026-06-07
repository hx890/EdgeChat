<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>设置 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell">
    <div class="page-card" style="max-width:480px;margin:0 auto">
        <h1 class="title">账号设置</h1>
        <p class="error-text" id="err" style="display:none"></p>
        <p class="muted" id="ok" style="display:none;color:var(--cool)">保存成功</p>

        <form id="profileForm" style="margin-bottom:24px">
            <label class="field">
                <span>显示名称</span>
                <input type="text" id="displayName" value="${user.displayName}" required />
            </label>
            <button class="button" type="submit">保存资料</button>
        </form>

        <hr style="border:none;border-top:1px solid var(--border);margin:24px 0" />

        <form id="passwordForm">
            <label class="field">
                <span>当前密码</span>
                <input type="password" id="currentPassword" required />
            </label>
            <label class="field">
                <span>新密码</span>
                <input type="password" id="newPassword" required />
            </label>
            <button class="button" type="submit">修改密码</button>
        </form>

        <hr style="border:none;border-top:1px solid var(--border);margin:24px 0" />
        <a href="/chat" class="button secondary" style="text-decoration:none">返回聊天</a>
    </div>
</div>
<script>
var API = '/api';
var TOKEN = localStorage.getItem('token') || '';
if (!TOKEN) { window.location.href = '/login'; }
function h() { return { 'Authorization': 'Bearer ' + TOKEN, 'Content-Type': 'application/json' }; }
function showErr(m) { var e=document.getElementById('err'); e.textContent=m; e.style.display='block'; document.getElementById('ok').style.display='none'; }
function showOk() { document.getElementById('err').style.display='none'; var o=document.getElementById('ok'); o.style.display='block'; setTimeout(function(){o.style.display='none';},3000); }

document.getElementById('profileForm').addEventListener('submit', function(e) {
    e.preventDefault();
    fetch(API + '/me/profile', { method:'PATCH', headers:h(), body:JSON.stringify({ displayName: document.getElementById('displayName').value.trim() }) })
        .then(function(res) { return res.json().then(function(d) { return { ok: res.ok, data: d }; }); })
        .then(function(result) {
            if (!result.ok) { showErr(result.data.error); return; }
            if (result.data.session) { localStorage.setItem('session', JSON.stringify(result.data.session)); }
            showOk();
        });
});

document.getElementById('passwordForm').addEventListener('submit', function(e) {
    e.preventDefault();
    fetch(API + '/auth/change-password', { method:'POST', headers:h(), body:JSON.stringify({ currentPassword: document.getElementById('currentPassword').value, newPassword: document.getElementById('newPassword').value }) })
        .then(function(res) { return res.json().then(function(d) { return { ok: res.ok, data: d }; }); })
        .then(function(result) {
            if (!result.ok) { showErr(result.data.error); return; }
            document.getElementById('currentPassword').value = '';
            document.getElementById('newPassword').value = '';
            showOk();
        });
});
</script>
</body>
</html>
