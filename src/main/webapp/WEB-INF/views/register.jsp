<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="<c:out value='${ui.htmlLang}'/>">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${ui['register.title']}"/> — Operation Oracle</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>

  <!-- ====== Navigation ====== -->
  <nav class="navbar-oracle">
    <a class="navbar-brand" href="${pageContext.request.contextPath}/">🔮 Operation Oracle</a>
    <div class="navbar-right">
      <a class="button secondary" href="${pageContext.request.contextPath}/login"><c:out value="${ui['register.login']}"/></a>
    </div>
  </nav>

  <main>
    <%@ include file="language-switcher.jspf" %>

    <div class="card-oracle animate-fade-in">
      <h1>📜 <c:out value="${ui['register.title']}"/></h1>
      <p style="text-align:center;color:#888;">填写出生信息，AI 将为你推演天命</p>
      <div class="divider-gold"></div>

      <form method="post" action="${pageContext.request.contextPath}/register">
        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">

        <%-- Username --%>
        <label>
          <c:out value="${ui['register.username']}"/>
          <input name="username" maxlength="50" required
                 value="<c:out value='${form.username}'/>"
                 placeholder="<c:out value='${ui['register.username']}'/>" autocomplete="username">
          <c:if test="${not empty errors.username}">
            <span class="error" role="alert"><c:out value="${errors.username}"/></span>
          </c:if>
        </label>

        <%-- Password --%>
        <label>
          <c:out value="${ui['register.password']}"/>
          <input type="password" name="password" minlength="8" required
                 placeholder="<c:out value='${ui['register.password']}'/>" autocomplete="new-password">
          <c:if test="${not empty errors.password}">
            <span class="error" role="alert"><c:out value="${errors.password}"/></span>
          </c:if>
        </label>

        <%-- Confirm password --%>
        <label>
          <c:out value="${ui['register.confirm']}"/>
          <input type="password" name="confirmPassword" minlength="8" required
                 placeholder="<c:out value='${ui['register.confirm']}'/>" autocomplete="new-password">
          <c:if test="${not empty errors.confirmPassword}">
            <span class="error" role="alert"><c:out value="${errors.confirmPassword}"/></span>
          </c:if>
        </label>

        <%-- Birth place --%>
        <label>
          <c:out value="${ui['register.place']}"/>
          <input name="birthPlace" maxlength="150" required
                 value="<c:out value='${form.birthPlace}'/>"
                 placeholder="<c:out value='${ui['register.place']}'/>" autocomplete="address-level2">
          <c:if test="${not empty errors.birthPlace}">
            <span class="error" role="alert"><c:out value="${errors.birthPlace}"/></span>
          </c:if>
        </label>

        <%-- Birth date --%>
        <label>
          <c:out value="${ui['register.date']}"/>
          <input type="date" name="birthDate" required
                 value="<c:out value='${form.birthDate}'/>">
          <c:if test="${not empty errors.birthDate}">
            <span class="error" role="alert"><c:out value="${errors.birthDate}"/></span>
          </c:if>
        </label>

        <%-- Birth time --%>
        <label>
          <c:out value="${ui['register.time']}"/>
          <input type="time" name="birthTime" required
                 value="<c:out value='${form.birthTime}'/>">
          <c:if test="${not empty errors.birthTime}">
            <span class="error" role="alert"><c:out value="${errors.birthTime}"/></span>
          </c:if>
        </label>

        <%-- Birth time zone (full IANA list) --%>
        <label for="birthZoneId">
          <c:out value="${ui['register.zone']}"/>
          <select id="birthZoneId" name="birthZoneId" required size="10">
            <optgroup label="Common time zones">
              <c:forEach items="${commonTimeZones}" var="zone">
                <option value="${zone}" ${form.birthZoneId eq zone ? 'selected' : ''}><c:out value="${zone}"/></option>
              </c:forEach>
            </optgroup>
            <optgroup label="All other IANA time zones">
              <c:forEach items="${remainingTimeZones}" var="zone">
                <option value="${zone}" ${form.birthZoneId eq zone ? 'selected' : ''}><c:out value="${zone}"/></option>
              </c:forEach>
            </optgroup>
          </select>
          <c:if test="${not empty errors.birthZoneId}">
            <span class="error" role="alert"><c:out value="${errors.birthZoneId}"/></span>
          </c:if>
        </label>

        <button type="submit"><c:out value="${ui['register.submit']}"/></button>
      </form>

      <div class="divider-gold"></div>
      <p style="text-align:center;color:#888;">
        <c:out value="${ui['register.loginPrompt']}"/>
        <a href="${pageContext.request.contextPath}/login" style="color:var(--gold);">
          <c:out value="${ui['register.login']}"/>
        </a>
      </p>
    </div>
  </main>

  <footer>
    <small>Operation Oracle · TBL 2026 ©</small>
  </footer>

</body>
</html>
