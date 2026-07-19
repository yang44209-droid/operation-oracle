<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Dashboard - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head>
<body><main><h1>Welcome, <c:out value="${user.username}"/></h1><dl>
<dt>Birth place</dt><dd><c:out value="${user.birthPlace}"/></dd>
<dt>Birth date</dt><dd><c:out value="${user.birthDate}"/></dd>
<dt>Birth time</dt><dd><c:out value="${user.birthTime}"/></dd>
<dt>Birth time zone</dt><dd><c:out value="${user.birthZoneId}"/></dd></dl>
<p class="notice">Fortune features are planned for the next phase and are not implemented yet.</p>
<form method="post" action="${pageContext.request.contextPath}/logout">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><button type="submit">Sign out</button></form>
</main></body></html>
