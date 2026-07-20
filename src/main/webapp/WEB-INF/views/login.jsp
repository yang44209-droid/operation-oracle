<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="<c:out value='${ui.htmlLang}'/>">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${ui['login.title']}"/> — Operation Oracle</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>

  <!-- ====== Navigation ====== -->
  <nav class="navbar-oracle">
    <a class="navbar-brand" href="${pageContext.request.contextPath}/">🔮 Operation Oracle</a>
    <div class="navbar-right">
      <a class="button secondary" href="${pageContext.request.contextPath}/register"><c:out value="${ui['login.register']}"/></a>
    </div>
  </nav>

  <main>
    <%@ include file="language-switcher.jspf" %>

    <div class="card-oracle animate-fade-in">
      <h1>🔐 <c:out value="${ui['login.title']}"/></h1>
      <div class="divider-gold"></div>

      <%-- Success notices --%>
      <c:if test="${param.registered eq '1'}">
        <p class="notice">Registration complete. You can now sign in.</p>
      </c:if>
      <c:if test="${param.loggedOut eq '1'}">
        <p class="notice">You have signed out.</p>
      </c:if>

      <%-- Server error --%>
      <c:if test="${not empty loginError}">
        <p class="error" role="alert"><c:out value="${loginError}"/></p>
      </c:if>

      <form method="post" action="${pageContext.request.contextPath}/login">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

        <label>
          <c:out value="${ui['login.username']}"/>
          <input name="username" required value="<c:out value='${username}'/>"
                 placeholder="<c:out value='${ui['login.username']}'/>" autocomplete="username">
        </label>

        <label>
          <c:out value="${ui['login.password']}"/>
          <input type="password" name="password" required
                 placeholder="<c:out value='${ui['login.password']}'/>" autocomplete="current-password">
        </label>

        <button type="submit"><c:out value="${ui['login.submit']}"/></button>
      </form>

      <div class="divider-gold"></div>
      <p style="text-align:center;color:#888;">
        <c:out value="${ui['login.registerPrompt']}"/>
        <a href="${pageContext.request.contextPath}/register" style="color:var(--gold);">
          <c:out value="${ui['login.register']}"/>
        </a>
      </p>
    </div>
  </main>

  <footer>
    <small>Operation Oracle · TBL 2026 ©</small>
  </footer>

</body>
</html>
