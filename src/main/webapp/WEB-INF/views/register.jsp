<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Register - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head>
<body><main><h1>Create account</h1>
<form method="post" action="${pageContext.request.contextPath}/register">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label>Username<input name="username" maxlength="50" required value="<c:out value='${form.username}'/>">
<c:if test="${not empty errors.username}"><span class="error"><c:out value="${errors.username}"/></span></c:if></label>
<label>Password<input type="password" name="password" minlength="8" required>
<c:if test="${not empty errors.password}"><span class="error"><c:out value="${errors.password}"/></span></c:if></label>
<label>Confirm password<input type="password" name="confirmPassword" minlength="8" required>
<c:if test="${not empty errors.confirmPassword}"><span class="error"><c:out value="${errors.confirmPassword}"/></span></c:if></label>
<label>Birth place<input name="birthPlace" maxlength="150" required value="<c:out value='${form.birthPlace}'/>">
<c:if test="${not empty errors.birthPlace}"><span class="error"><c:out value="${errors.birthPlace}"/></span></c:if></label>
<label>Birth date<input type="date" name="birthDate" required value="<c:out value='${form.birthDate}'/>">
<c:if test="${not empty errors.birthDate}"><span class="error"><c:out value="${errors.birthDate}"/></span></c:if></label>
<label>Birth time<input type="time" name="birthTime" required value="<c:out value='${form.birthTime}'/>">
<c:if test="${not empty errors.birthTime}"><span class="error"><c:out value="${errors.birthTime}"/></span></c:if></label>
<label for="birthZoneId">Birth time zone<select id="birthZoneId" name="birthZoneId" required size="10">
<optgroup label="Common time zones"><c:forEach items="${commonTimeZones}" var="zone">
<option value="${zone}" ${form.birthZoneId eq zone ? 'selected' : ''}><c:out value="${zone}"/></option>
</c:forEach></optgroup>
<optgroup label="All other IANA time zones"><c:forEach items="${remainingTimeZones}" var="zone">
<option value="${zone}" ${form.birthZoneId eq zone ? 'selected' : ''}><c:out value="${zone}"/></option>
</c:forEach></optgroup></select>
<c:if test="${not empty errors.birthZoneId}"><span class="error"><c:out value="${errors.birthZoneId}"/></span></c:if></label>
<button type="submit">Register</button></form><p>Already registered? <a href="${pageContext.request.contextPath}/login">Sign in</a>.</p>
</main></body></html>
