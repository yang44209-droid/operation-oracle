<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Generate Fortune - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head>
<body><main><h1>Generate Fortune</h1>
<p class="notice">Currently using Mock BaZi and Mock AI interpretation. For education and entertainment only.</p>
<h2>Saved birth profile</h2><dl>
<dt>Birth place</dt><dd><c:out value="${user.birthPlace}"/></dd>
<dt>Birth date</dt><dd><c:out value="${user.birthDate}"/></dd>
<dt>Birth time</dt><dd><c:out value="${user.birthTime}"/></dd>
<dt>Birth time zone</dt><dd><c:out value="${user.birthZoneId}"/></dd></dl>
<c:if test="${not empty formError}"><p class="error" role="alert"><c:out value="${formError}"/></p></c:if>
<form method="post" action="${pageContext.request.contextPath}/fortune">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<fieldset><legend>Interests (select one or more)</legend><div class="options">
<c:forEach var="option" items="${interestOptions}"><label class="choice"><input type="checkbox" name="interests" value="${option.code}" <c:if test="${selectedInterests.contains(option.code)}">checked</c:if>><c:out value="${option.code}"/></label></c:forEach>
</div></fieldset>
<label for="language">Response language<select id="language" name="language" required><option value="">Choose a language</option>
<c:forEach var="option" items="${languageOptions}"><option value="${option.code}" <c:if test="${selectedLanguage == option.code}">selected</c:if>><c:choose><c:when test="${option.code == 'zh-CN'}">简体中文</c:when><c:when test="${option.code == 'en'}">English</c:when><c:otherwise>日本語</c:otherwise></c:choose></option></c:forEach>
</select></label><button type="submit">Generate fortune</button></form>
<p><a class="button secondary" href="${pageContext.request.contextPath}/dashboard">Back to Dashboard</a></p>
</main></body></html>
