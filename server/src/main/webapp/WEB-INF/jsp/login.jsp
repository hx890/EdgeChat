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
    <div class="page-shell login-shell">
        <div class="page-card login-card">
            <p class="tag">欢迎回来</p>
            <h1 class="title">${site.siteName}</h1>
            <p class="subtitle">登录后即可继续与团队协作，消息与进展一目了然。</p>
            <c:if test="${registered}">
                <p class="muted" style="color:var(--cool)">注册成功，现在可以使用新账号登录。</p>
            </c:if>
            <p class="error-text" id="login-error" style="display:none"></p>
            <form id="login-form">
                <label class="field">
                    <span>用户名</span>
                    <input type="text" id="username" name="username" autocomplete="username" required />
                </label>
                <label class="field">
                    <span>密码</span>
                    <input type="password" id="password" name="password" autocomplete="current-password" required />
                </label>
                <div class="login-actions">
                    <button class="button" type="submit" id="login-btn">登录</button>
                </div>
            </form>
        </div>
    </div>
    <script>
        var API = '/api';
        document.getElementById('login-form').addEventListener('submit', function(e) {
            e.preventDefault();
            var btn = document.getElementById('login-btn');
            var errEl = document.getElementById('login-error');
            btn.disabled = true;
            btn.textContent = '登录中...';
            errEl.style.display = 'none';
            fetch(API + '/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    username: document.getElementById('username').value.trim(),
                    password: document.getElementById('password').value
                })
            }).then(function(res) {
                return res.json().then(function(data) { return { ok: res.ok, data: data }; });
            }).then(function(result) {
                if (!result.ok) {
                    errEl.textContent = result.data.error || '登录失败';
                    errEl.style.display = 'block';
                    return;
                }
                localStorage.setItem('token', result.data.token);
                localStorage.setItem('session', JSON.stringify(result.data.session));
                window.location.href = '/chat';
            }).catch(function() {
                errEl.textContent = '网络错误';
                errEl.style.display = 'block';
            }).finally(function() {
                btn.disabled = false;
                btn.textContent = '登录';
            });
        });
    </script>
</body>
</html>
