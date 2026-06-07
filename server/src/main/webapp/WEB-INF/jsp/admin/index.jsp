<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>管理后台 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell">
    <div style="max-width:960px;margin:0 auto">
        <header style="display:flex;align-items:center;justify-content:space-between;margin-bottom:24px">
            <h1 class="title" style="margin:0">管理后台</h1>
            <a href="/chat" class="button secondary" style="text-decoration:none;font-size:0.82rem">返回聊天</a>
        </header>
        <nav style="display:flex;gap:8px;margin-bottom:24px;flex-wrap:wrap">
            <a href="/admin" class="button secondary" style="text-decoration:none;font-size:0.82rem">概览</a>
            <a href="/admin/users" class="button secondary" style="text-decoration:none;font-size:0.82rem">用户</a>
            <a href="/admin/channels" class="button secondary" style="text-decoration:none;font-size:0.82rem">频道</a>
            <a href="/admin/invites" class="button secondary" style="text-decoration:none;font-size:0.82rem">邀请链接</a>
            <a href="/admin/messages" class="button secondary" style="text-decoration:none;font-size:0.82rem">消息</a>
            <a href="/admin/settings" class="button secondary" style="text-decoration:none;font-size:0.82rem">站点设置</a>
        </nav>
        <div id="overviewContent">
            <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:16px;margin-bottom:24px">
                <div class="page-card" style="text-align:center"><h3 id="userCount">-</h3><p class="muted">用户</p></div>
                <div class="page-card" style="text-align:center"><h3 id="channelCount">-</h3><p class="muted">频道</p></div>
                <div class="page-card" style="text-align:center"><h3 id="dmCount">-</h3><p class="muted">私信</p></div>
            </div>
            <div class="page-card">
                <h2 style="margin-top:0">最近用户</h2>
                <table class="admin-table" id="usersTable"><thead><tr><th>ID</th><th>用户名</th><th>显示名</th><th>状态</th><th>注册时间</th></tr></thead><tbody></tbody></table>
            </div>
        </div>
    </div>
</div>
<script>
var API='/api'; var TOKEN=localStorage.getItem('token')||'';
function h(){return{'Authorization':'Bearer '+TOKEN,'Content-Type':'application/json'};}
function esc(s){var d=document.createElement('div');d.textContent=s||'';return d.innerHTML;}
function fmt(ts){if(!ts)return'-';return new Date(ts).toLocaleDateString('zh-CN');}
function loadOverview(){
    fetch(API+'/admin/overview',{headers:h()}).then(function(res){
        if(res.status===401||res.status===403){window.location.href='/chat';return null;}
        return res.json();
    }).then(function(data){
        if(!data)return;
        document.getElementById('userCount').textContent=(data.users||[]).length;
        document.getElementById('channelCount').textContent=(data.channels||[]).length;
        document.getElementById('dmCount').textContent=(data.dms||[]).length;
        var tbody=document.querySelector('#usersTable tbody');
        tbody.innerHTML=(data.users||[]).slice(0,10).map(function(u){
            return '<tr><td>'+u.id+'</td><td>'+esc(u.username)+'</td><td>'+esc(u.displayName)+'</td><td>'+(u.isDisabled?'禁用':'正常')+'</td><td>'+fmt(u.createdAt)+'</td></tr>';
        }).join('');
    });
}
loadOverview();
</script>
</body>
</html>
