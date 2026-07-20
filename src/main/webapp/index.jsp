<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="<c:out value='${ui.htmlLang}'/>">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${ui['home.title']}"/> — <c:out value="${ui['home.intro']}"/></title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>

  <!-- ====== Navigation ====== -->
  <nav class="navbar-oracle">
    <a class="navbar-brand" href="${pageContext.request.contextPath}/">🔮 Operation Oracle</a>
    <div class="navbar-right">
      <a class="button secondary" href="${pageContext.request.contextPath}/login"><c:out value="${ui['home.login']}"/></a>
      <a class="button" href="${pageContext.request.contextPath}/register"><c:out value="${ui['home.register']}"/></a>
    </div>
  </nav>

  <main>
    <%@ include file="WEB-INF/views/language-switcher.jspf" %>

    <!-- ====== Hero card ====== -->
    <div class="card-oracle animate-fade-in" style="text-align:center;">
      <h1 class="glow-text" style="font-size:2.2rem;">⚛ <c:out value="${ui['home.title']}"/></h1>
      <div class="divider-gold"></div>

      <p style="font-size:1.15rem;color:#ccc;line-height:1.8;">
        <c:out value="${ui['home.intro']}"/>
      </p>
      <p style="color:#999;font-size:1rem;">
        输入出生时辰 · 解锁八字命盘 · 获取 AI 深度解读
      </p>

      <div class="divider-gold"></div>

      <!-- Feature cards -->
      <div class="features">
        <div class="feature-item">
          <div class="feature-icon">📅</div>
          <h5>时辰转换</h5>
          <small>公历 → 北京时间 → 八字</small>
        </div>
        <div class="feature-item">
          <div class="feature-icon">🎯</div>
          <h5>精准推演</h5>
          <small>天干地支 · 四柱命盘</small>
        </div>
        <div class="feature-item">
          <div class="feature-icon">🌍</div>
          <h5>多语言解读</h5>
          <small>中文 · English · 日本語</small>
        </div>
      </div>

      <div class="divider-gold"></div>

      <!-- CTA -->
      <a class="button" href="${pageContext.request.contextPath}/register"
         style="font-size:1.1rem;padding:1rem 2.5rem;">
        🚀 开始你的天命之旅
      </a>
      <p style="color:#555;font-size:0.85rem;margin-top:1rem;">
        ⚠️ 娱乐性质 · 仅供学术参考 · 不构成专业建议
      </p>
    </div>

    <p style="text-align:center;">
      <a href="${pageContext.request.contextPath}/health" style="color:var(--gold);font-size:0.85rem;">
        <c:out value="${ui['home.health']}"/>
      </a>
    </p>
  </main>

  <footer>
    <small>Operation Oracle · TBL 2026 ©</small>
  </footer>

</body>
</html>
