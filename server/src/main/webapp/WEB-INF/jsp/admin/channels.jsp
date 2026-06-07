<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>频道管理 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell">
    <div style="max-width:960px;margin:0 auto">
        <header style="display:flex;align-items:center;justify-content:space-between;margin-bottom:24px">
            <h1 class="title" style="margin:0">频道管理</h1>
            <a href="/admin" class="button secondary" style="text-decoration:none;font-size:0.82rem">返回</a>
        </header>
        <div class="page-card">
            <table class="admin-table" id="channelsTable">
                <thead><tr><th>ID</th><th>名称</th><th>类型</th><th>成员</th><th>消息</th><th>创建时间</th><th>操作</th></tr></thead>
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
function loadChannels(){
    fetch(API+'/admin/channels',{headers:h()}).then(function(r){return r.json();}).then(function(data){
        var tbody=document.querySelector('#channelsTable tbody');
        tbody.innerHTML=(data.channels||[]).map(function(ch){
            return '<tr><td>'+ch.id+'</td><td>'+esc(ch.name)+'</td><td>'+(ch.kind==='public'?'公开':'私有')+'</td>'+
                '<td>'+(ch.memberCount||0)+'</td><td>'+(ch.messageCount||0)+'</td><td>'+fmt(ch.createdAt)+'</td>'+
                '<td><button class="button secondary" style="font-size:0.78rem;padding:4px 8px;color:var(--danger)" onclick="deleteCh('+ch.id+')">删除</button></td></tr>';
        }).join('');
    });
}
function deleteCh(id){if(!confirm('确定删除该频道？'))return;fetch(API+'/admin/channels/'+id,{method:'DELETE',headers:h()}).then(function(){loadChannels();});}
loadChannels();
</script>
</body>
</html>
