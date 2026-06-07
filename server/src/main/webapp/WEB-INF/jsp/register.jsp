<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>注册 - ${site.siteName}</title>
    <link rel="stylesheet" href="/css/styles.css" />
</head>
<body>
    <div class="page-shell login-shell">
        <div class="page-card login-card">
            <p class="tag">创建账号</p>
            <h1 class="title">${site.siteName}</h1>
            <p class="subtitle">填写以下信息完成注册。</p>
            <p class="error-text" id="reg-error" style="display:none"></p>
            <form id="reg-form">
                <label class="field">
                    <span>用户名</span>
                    <input type="text" id="username" name="username" autocomplete="username" required />
                </label>
                <label class="field">
                    <span>密码</span>
                    <input type="password" id="password" name="password" autocomplete="new-password" required />
                </label>
                <label class="field">
                    <span>显示名称（选填）</span>
                    <input type="text" id="displayName" name="displayName" />
                </label>
                <div class="login-actions">
                    <button class="button" type="submit" id="reg-btn">注册</button>
                </div>
            </form>
        </div>
    </div>
    <script>
        var token = '${token}';
        document.getElementById('reg-form').addEventListener('submit', function(e) {
            e.preventDefault();
            var btn = document.getElementById('reg-btn');
            var errEl = document.getElementById('reg-error');
            btn.disabled = true;
            btn.textContent = '注册中...';
            errEl.style.display = 'none';
            fetch('/api/register-links/' + encodeURIComponent(token) + '/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    username: document.getElementById('username').value.trim(),
                    password: document.getElementById('password').value,
                    displayName: document.getElementById('displayName').value.trim()
                })
            }).then(function(res) {
                return res.json().then(function(data) { return { ok: res.ok, data: data }; });
            }).then(function(result) {
                if (!result.ok) {
                    errEl.textContent = result.data.error || '注册失败';
                    errEl.style.display = 'block';
                    return;
                }
                window.location.href = '/login?registered=1';
            }).catch(function() {
                errEl.textContent = '网络错误';
                errEl.style.display = 'block';
            }).finally(function() {
                btn.disabled = false;
                btn.textContent = '注册';
            });
        });
    </script>
</body>
</html>
