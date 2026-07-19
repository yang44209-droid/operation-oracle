<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %><%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="<c:out value='${ui.htmlLang}'/>"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><c:out value="${ui['dashboard.title']}"/> - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head><body><main>
<%@ include file="language-switcher.jspf" %><h1><c:out value="${ui['dashboard.welcome']}"/>, <c:out value="${user.username}"/></h1><dl>
<dt><c:out value="${ui['profile.place']}"/></dt><dd><c:out value="${user.birthPlace}"/></dd><dt><c:out value="${ui['profile.date']}"/></dt><dd><c:out value="${user.birthDate}"/></dd>
<dt><c:out value="${ui['profile.time']}"/></dt><dd><c:out value="${user.birthTime}"/></dd><dt><c:out value="${ui['profile.zone']}"/></dt><dd><c:out value="${user.birthZoneId}"/></dd></dl>
<p><a class="button" href="${pageContext.request.contextPath}/fortune"><c:out value="${ui['dashboard.generate']}"/></a></p>
<form method="post" action="${pageContext.request.contextPath}/logout"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><button type="submit"><c:out value="${ui['dashboard.logout']}"/></button></form>
</main></body></html>
