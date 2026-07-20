<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="<c:out value='${ui.htmlLang}'/>">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${ui['dashboard.title']}"/> — Operation Oracle</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>

  <!-- ====== Navigation ====== -->
  <nav class="navbar-oracle">
    <a class="navbar-brand" href="${pageContext.request.contextPath}/dashboard">🔮 Operation Oracle</a>
    <div class="navbar-right">
      <span>👤 <c:out value="${user.username}"/></span>
      <form method="post" action="${pageContext.request.contextPath}/logout" style="margin:0;display:inline;">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
        <button type="submit" class="secondary" style="padding:0.4rem 1.2rem;font-size:0.9rem;">
          <c:out value="${ui['dashboard.logout']}"/>
        </button>
      </form>
    </div>
  </nav>

  <main>
    <%@ include file="language-switcher.jspf" %>

    <!-- ====== Welcome ====== -->
    <div class="card-oracle animate-fade-in">
      <h1>⚛ <c:out value="${ui['dashboard.welcome']}"/>, <c:out value="${user.username}"/></h1>
      <div class="divider-gold"></div>

      <h2 style="font-size:1.1rem;">📋 <c:out value="${ui['fortune.profile']}"/></h2>
      <dl>
        <dt><c:out value="${ui['profile.place']}"/></dt>
        <dd><c:out value="${user.birthPlace}"/></dd>

        <dt><c:out value="${ui['profile.date']}"/></dt>
        <dd><c:out value="${user.birthDate}"/></dd>

        <dt><c:out value="${ui['profile.time']}"/></dt>
        <dd><c:out value="${user.birthTime}"/></dd>

        <dt><c:out value="${ui['profile.zone']}"/></dt>
        <dd><c:out value="${user.birthZoneId}"/></dd>
      </dl>

      <div class="divider-gold"></div>

      <div class="actions" style="justify-content:center;">
        <a class="button" href="${pageContext.request.contextPath}/fortune"
           style="font-size:1.1rem;padding:1rem 2.5rem;">
          🔮 <c:out value="${ui['dashboard.generate']}"/>
        </a>
      </div>
    </div>
  </main>

  <footer>
    <small>Operation Oracle · TBL 2026 ©</small>
  </footer>

</body>
</html>
