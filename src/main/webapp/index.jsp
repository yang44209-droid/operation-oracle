<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %><%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="<c:out value='${ui.htmlLang}'/>"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><c:out value="${ui['home.title']}"/></title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head><body><main>
<%@ include file="WEB-INF/views/language-switcher.jspf" %><h1><c:out value="${ui['home.title']}"/></h1><p><c:out value="${ui['home.intro']}"/></p><nav class="actions">
<a class="button" href="${pageContext.request.contextPath}/register"><c:out value="${ui['home.register']}"/></a><a class="button secondary" href="${pageContext.request.contextPath}/login"><c:out value="${ui['home.login']}"/></a>
<a href="${pageContext.request.contextPath}/health"><c:out value="${ui['home.health']}"/></a></nav></main></body></html>
