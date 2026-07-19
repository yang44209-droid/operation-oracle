<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Sign in - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head>
<body><main><h1>Sign in</h1>
<c:if test="${param.registered eq '1'}"><p class="notice">Registration complete. You can now sign in.</p></c:if>
<c:if test="${param.loggedOut eq '1'}"><p class="notice">You have signed out.</p></c:if>
<c:if test="${not empty loginError}"><p class="error"><c:out value="${loginError}"/></p></c:if>
<form method="post" action="${pageContext.request.contextPath}/login">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label>Username<input name="username" required value="<c:out value='${username}'/>"></label>
<label>Password<input type="password" name="password" required></label>
<button type="submit">Sign in</button></form><p>Need an account? <a href="${pageContext.request.contextPath}/register">Register</a>.</p>
</main></body></html>
