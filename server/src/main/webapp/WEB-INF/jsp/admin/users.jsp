<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>用户管理 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell">
    <div style="max-width:960px;margin:0 auto">
        <header style="display:flex;align-items:center;justify-content:space-between;margin-bottom:24px">
            <h1 class="title" style="margin:0">用户管理</h1>
            <div style="display:flex;gap:8px">
                <button class="button" id="createUserBtn">创建用户</button>
                <a href="/admin" class="button secondary" style="text-decoration:none;font-size:0.82rem">返回</a>
            </div>
        </header>
        <div id="createUserPanel" style="display:none;margin-bottom:16px" class="page-card">
            <h3 style="margin-top:0">创建用户</h3>
            <p class="error-text" id="createErr" style="display:none"></p>
            <form id="createForm" style="display:grid;gap:12px">
                <label class="field"><span>用户名</span><input type="text" id="newUsername" required /></label>
                <label class="field"><span>密码</span><input type="password" id="newPassword" required /></label>
                <label class="field"><span>显示名称</span><input type="text" id="newDisplayName" /></label>
                <button class="button" type="submit">创建</button>
            </form>
        </div>
        <div class="page-card">
            <table class="admin-table" id="usersTable">
                <thead><tr><th>ID</th><th>用户名</th><th>显示名</th><th>状态</th><th>注册时间</th><th>操作</th></tr></thead>
                <tbody></tbody>
            </table>
        </div>
    </div>
</div>
<script>
var API='/api';var TOKEN=localStorage.getItem('token')||'';
function h(){return{'Authorization':'Bearer '+TOKEN,'Content-Type':'application/json'};}
function esc(s){var d=document.createElement('div');d.textContent=s||'';return d.innerHTML;}
function fmt(ts){if(!ts)return'-';return new Date(ts).toLocaleDateString('zh-CN');}
function loadUsers(){
    fetch(API+'/admin/users',{headers:h()}).then(function(r){return r.json();}).then(function(data){
        var tbody=document.querySelector('#usersTable tbody');
        tbody.innerHTML=(data.users||[]).map(function(u){
            return '<tr><td>'+u.id+'</td><td>'+esc(u.username)+'</td><td>'+esc(u.displayName)+'</td>'+
                '<td>'+(u.isDisabled?'<span style="color:var(--danger)">禁用</span>':'正常')+'</td><td>'+fmt(u.createdAt)+'</td>'+
                '<td style="display:flex;gap:4px;flex-wrap:wrap">'+
                '<button class="button secondary" style="font-size:0.78rem;padding:4px 8px" onclick="toggleUser('+u.id+','+u.isDisabled+')">'+(u.isDisabled?'启用':'禁用')+'</button>'+
                '<button class="button secondary" style="font-size:0.78rem;padding:4px 8px" onclick="resetPwd('+u.id+')">重置密码</button>'+
                '<button class="button secondary" style="font-size:0.78rem;padding:4px 8px;color:var(--danger)" onclick="deleteUser('+u.id+')">删除</button></td></tr>';
        }).join('');
    });
}
document.getElementById('createUserBtn').addEventListener('click',function(){
    var p=document.getElementById('createUserPanel');p.style.display=p.style.display==='none'?'block':'none';
});
document.getElementById('createForm').addEventListener('submit',function(e){
    e.preventDefault();
    fetch(API+'/admin/users',{method:'POST',headers:h(),body:JSON.stringify({
        username:document.getElementById('newUsername').value.trim(),
        password:document.getElementById('newPassword').value,
        displayName:document.getElementById('newDisplayName').value.trim()
    })}).then(function(r){return r.json();}).then(function(data){
        if(data.error){document.getElementById('createErr').textContent=data.error;document.getElementById('createErr').style.display='block';return;}
        document.getElementById('createUserPanel').style.display='none';loadUsers();
    });
});
function toggleUser(id,disabled){fetch(API+'/admin/users/'+id,{method:'PATCH',headers:h(),body:JSON.stringify({isDisabled:!disabled})}).then(function(){loadUsers();});}
function resetPwd(id){var pwd=prompt('输入新密码:');if(!pwd)return;fetch(API+'/admin/users/'+id+'/reset-password',{method:'POST',headers:h(),body:JSON.stringify({password:pwd})}).then(function(){alert('密码已重置');});}
function deleteUser(id){if(!confirm('确定删除该用户？'))return;fetch(API+'/admin/users/'+id,{method:'DELETE',headers:h()}).then(function(){loadUsers();});}
loadUsers();
</script>
</body>
</html>
