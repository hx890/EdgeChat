<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>消息搜索 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell">
    <div style="max-width:960px;margin:0 auto">
        <header style="display:flex;align-items:center;justify-content:space-between;margin-bottom:24px">
            <h1 class="title" style="margin:0">消息搜索</h1>
            <a href="/admin" class="button secondary" style="text-decoration:none;font-size:0.82rem">返回</a>
        </header>
        <div class="page-card" style="margin-bottom:16px">
            <form id="searchForm" style="display:flex;gap:8px;flex-wrap:wrap;align-items:end">
                <label class="field" style="flex:1;min-width:200px"><span>关键词</span><input type="text" id="keyword" /></label>
                <button class="button" type="submit">搜索</button>
            </form>
        </div>
        <div class="page-card">
            <table class="admin-table" id="messagesTable">
                <thead><tr><th>ID</th><th>发送者</th><th>内容</th><th>房间</th><th>时间</th></tr></thead>
                <tbody></tbody>
            </table>
        </div>
    </div>
</div>
<script>
var API='/api';var TOKEN=localStorage.getItem('token')||'';
function h(){return{'Authorization':'Bearer '+TOKEN,'Content-Type':'application/json'};}
function esc(s){var d=document.createElement('div');d.textContent=s||'';return d.innerHTML;}
function fmt(ts){if(!ts)return'-';return new Date(ts).toLocaleString('zh-CN');}
document.getElementById('searchForm').addEventListener('submit',function(e){
    e.preventDefault();
    var kw=document.getElementById('keyword').value.trim();
    var params=new URLSearchParams();if(kw)params.set('keyword',kw);
    fetch(API+'/admin/messages/search?'+params,{headers:h()}).then(function(r){return r.json();}).then(function(data){
        var tbody=document.querySelector('#messagesTable tbody');
        tbody.innerHTML=(data.messages||[]).map(function(m){
            return '<tr><td>'+m.id+'</td><td>'+esc(m.sender?m.sender.displayName:'?')+'</td>'+
                '<td style="max-width:300px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">'+esc(m.content)+'</td>'+
                '<td>'+esc(m.room?m.room.name:'?')+'</td><td>'+fmt(m.createdAt)+'</td></tr>';
        }).join('');
    });
});
</script>
</body>
</html>
