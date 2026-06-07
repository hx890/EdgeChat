<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>邀请链接 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell">
    <div style="max-width:960px;margin:0 auto">
        <header style="display:flex;align-items:center;justify-content:space-between;margin-bottom:24px">
            <h1 class="title" style="margin:0">邀请链接</h1>
            <div style="display:flex;gap:8px">
                <button class="button" id="createBtn">创建链接</button>
                <a href="/admin" class="button secondary" style="text-decoration:none;font-size:0.82rem">返回</a>
            </div>
        </header>
        <div id="createPanel" style="display:none;margin-bottom:16px" class="page-card">
            <form id="createForm" style="display:grid;gap:12px">
                <label class="field"><span>备注</span><input type="text" id="noteInput" /></label>
                <button class="button" type="submit">创建</button>
            </form>
        </div>
        <div class="page-card">
            <table class="admin-table" id="invitesTable">
                <thead><tr><th>ID</th><th>Token</th><th>备注</th><th>创建者</th><th>状态</th><th>创建时间</th><th>操作</th></tr></thead>
                <tbody></tbody>
            </table>
        </div>
    </div>
</div>
<script>
var API='/api';var TOKEN=localStorage.getItem('token')||'';
var BASE=window.location.origin;
function h(){return{'Authorization':'Bearer '+TOKEN,'Content-Type':'application/json'};}
function esc(s){var d=document.createElement('div');d.textContent=s||'';return d.innerHTML;}
function fmt(ts){if(!ts)return'-';return new Date(ts).toLocaleDateString('zh-CN');}
function loadInvites(){
    fetch(API+'/admin/register-links',{headers:h()}).then(function(r){return r.json();}).then(function(data){
        var tbody=document.querySelector('#invitesTable tbody');
        tbody.innerHTML=(data.invites||[]).map(function(inv){
            var link=BASE+'/register/'+inv.token;
            var status=inv.isAvailable?'<span style="color:var(--cool)">可用</span>':'<span style="color:var(--text-soft)">已使用/撤销</span>';
            var revokeBtn=inv.isAvailable?'<button class="button secondary" style="font-size:0.78rem;padding:4px 8px;color:var(--danger)" onclick="revoke('+inv.id+')">撤销</button>':'';
            return '<tr><td>'+inv.id+'</td><td style="font-size:0.78rem;word-break:break-all"><a href="'+esc(link)+'" target="_blank">'+esc(inv.token.substring(0,12))+'...</a></td>'+
                '<td>'+esc(inv.note)+'</td><td>'+esc(inv.creatorDisplayName)+'</td><td>'+status+'</td><td>'+fmt(inv.createdAt)+'</td><td>'+revokeBtn+'</td></tr>';
        }).join('');
    });
}
document.getElementById('createBtn').addEventListener('click',function(){
    var p=document.getElementById('createPanel');p.style.display=p.style.display==='none'?'block':'none';
});
document.getElementById('createForm').addEventListener('submit',function(e){
    e.preventDefault();
    fetch(API+'/admin/register-links',{method:'POST',headers:h(),body:JSON.stringify({note:document.getElementById('noteInput').value.trim()})})
        .then(function(){document.getElementById('createPanel').style.display='none';document.getElementById('noteInput').value='';loadInvites();});
});
function revoke(id){if(!confirm('确定撤销该链接？'))return;fetch(API+'/admin/register-links/'+id,{method:'DELETE',headers:h()}).then(function(){loadInvites();});}
loadInvites();
</script>
</body>
</html>
