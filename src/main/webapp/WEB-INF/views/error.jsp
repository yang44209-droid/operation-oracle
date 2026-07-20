<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="<c:out value='${ui.htmlLang}'/>">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${ui['error.title']}"/> — Operation Oracle</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>

  <!-- ====== Navigation ====== -->
  <nav class="navbar-oracle">
    <a class="navbar-brand" href="${pageContext.request.contextPath}/">🔮 Operation Oracle</a>
  </nav>

  <main>
    <%@ include file="language-switcher.jspf" %>

    <div class="card-oracle animate-fade-in" style="text-align:center;">
      <h1>⚠️ <c:out value="${ui['error.heading']}"/></h1>
      <div class="divider-gold"></div>

      <p style="color:#ccc;line-height:1.8;margin:1.5rem 0;">
        <c:out value="${ui['error.message']}"/>
      </p>

      <p style="color:#666;font-size:0.85rem;">
        页面不会显示敏感诊断信息。
      </p>

      <a class="button" href="${pageContext.request.contextPath}/">
        🏠 <c:out value="${ui['error.home']}"/>
      </a>
    </div>
  </main>

  <footer>
    <small>Operation Oracle · TBL 2026 ©</small>
  </footer>

</body>
</html>
