<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %><%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="<c:out value='${ui.htmlLang}'/>"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><c:out value="${ui['error.title']}"/> - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head><body><main>
<%@ include file="language-switcher.jspf" %><h1><c:out value="${ui['error.heading']}"/></h1><p><c:out value="${ui['error.message']}"/></p><a href="${pageContext.request.contextPath}/"><c:out value="${ui['error.home']}"/></a>
</main></body></html>
