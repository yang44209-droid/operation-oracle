<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="<c:out value='${ui.htmlLang}'/>">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${ui['fortune.title']}"/> — Operation Oracle</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>

  <!-- ====== Navigation ====== -->
  <nav class="navbar-oracle">
    <a class="navbar-brand" href="${pageContext.request.contextPath}/dashboard">🔮 Operation Oracle</a>
    <div class="navbar-right">
      <span>👤 <c:out value="${user.username}"/></span>
    </div>
  </nav>

  <main>
    <%@ include file="language-switcher.jspf" %>

    <div class="card-oracle animate-fade-in">
      <h1>🔮 <c:out value="${ui['fortune.title']}"/></h1>
      <p class="notice"><c:out value="${ui['fortune.notice']}"/></p>
      <div class="divider-gold"></div>

      <%-- Profile summary --%>
      <h2><c:out value="${ui['fortune.profile']}"/></h2>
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

      <%-- Form error --%>
      <c:if test="${not empty formError}">
        <p class="error" role="alert"><c:out value="${formError}"/></p>
      </c:if>

      <%-- Interest selection form --%>
      <form method="post" action="${pageContext.request.contextPath}/fortune">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

        <fieldset>
          <legend>🎯 <c:out value="${ui['fortune.interests']}"/></legend>
          <div class="options">
            <c:forEach var="option" items="${interestOptions}">
              <label class="choice">
                <input type="checkbox" name="interests" value="${option.code}"
                       <c:if test="${selectedInterests.contains(option.code)}">checked</c:if>>
                <c:out value="${ui.getInterestLabel(option.code)}"/>
              </label>
            </c:forEach>
          </div>
        </fieldset>

        <button type="submit" style="font-size:1.1rem;padding:1rem 2rem;">
          🔮 <c:out value="${ui['fortune.submit']}"/>
        </button>
      </form>
    </div>

    <div class="actions" style="justify-content:center;">
      <a class="button secondary" href="${pageContext.request.contextPath}/dashboard">
        ← <c:out value="${ui['fortune.back']}"/>
      </a>
    </div>
  </main>

  <footer>
    <small>Operation Oracle · TBL 2026 ©</small>
  </footer>

</body>
</html>
