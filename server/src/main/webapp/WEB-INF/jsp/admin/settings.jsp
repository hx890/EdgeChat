<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>站点设置 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
<div class="page-shell">
    <div style="max-width:480px;margin:0 auto">
        <header style="display:flex;align-items:center;justify-content:space-between;margin-bottom:24px">
            <h1 class="title" style="margin:0">站点设置</h1>
            <a href="/admin" class="button secondary" style="text-decoration:none;font-size:0.82rem">返回</a>
        </header>
        <div class="page-card">
            <p class="error-text" id="err" style="display:none"></p>
            <p class="muted" id="ok" style="display:none;color:var(--cool)">保存成功</p>
            <form id="settingsForm" style="display:grid;gap:12px">
                <label class="field"><span>站点名称</span><input type="text" id="siteName" value="${site.siteName}" required /></label>
                <label class="field"><span>站点图标 URL</span><input type="text" id="siteIconUrl" value="${site.siteIconUrl}" /></label>
                <button class="button" type="submit">保存</button>
            </form>
        </div>
    </div>
</div>
<script>
var API='/api';var TOKEN=localStorage.getItem('token')||'';
function h(){return{'Authorization':'Bearer '+TOKEN,'Content-Type':'application/json'};}
document.getElementById('settingsForm').addEventListener('submit',function(e){
    e.preventDefault();
    fetch(API+'/admin/site-settings',{method:'PATCH',headers:h(),body:JSON.stringify({
        siteName:document.getElementById('siteName').value.trim(),
        siteIconUrl:document.getElementById('siteIconUrl').value.trim()
    })}).then(function(r){return r.json();}).then(function(data){
        if(data.error){document.getElementById('err').textContent=data.error;document.getElementById('err').style.display='block';return;}
        document.getElementById('err').style.display='none';
        var o=document.getElementById('ok');o.style.display='block';setTimeout(function(){o.style.display='none';},3000);
    });
});
</script>
</body>
</html>
