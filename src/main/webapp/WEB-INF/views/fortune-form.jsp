<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %><%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="<c:out value='${ui.htmlLang}'/>"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><c:out value="${ui['fortune.title']}"/> - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head><body><main>
<%@ include file="language-switcher.jspf" %><h1><c:out value="${ui['fortune.title']}"/></h1><p class="notice"><c:out value="${ui['fortune.notice']}"/></p>
<h2><c:out value="${ui['fortune.profile']}"/></h2><dl><dt><c:out value="${ui['profile.place']}"/></dt><dd><c:out value="${user.birthPlace}"/></dd>
<dt><c:out value="${ui['profile.date']}"/></dt><dd><c:out value="${user.birthDate}"/></dd><dt><c:out value="${ui['profile.time']}"/></dt><dd><c:out value="${user.birthTime}"/></dd>
<dt><c:out value="${ui['profile.zone']}"/></dt><dd><c:out value="${user.birthZoneId}"/></dd></dl>
<c:if test="${not empty formError}"><p class="error" role="alert"><c:out value="${formError}"/></p></c:if>
<form method="post" action="${pageContext.request.contextPath}/fortune"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<fieldset><legend><c:out value="${ui['fortune.interests']}"/></legend><div class="options"><c:forEach var="option" items="${interestOptions}">
<label class="choice"><input type="checkbox" name="interests" value="${option.code}" <c:if test="${selectedInterests.contains(option.code)}">checked</c:if>><c:out value="${ui.getInterestLabel(option.code)}"/></label></c:forEach></div></fieldset>
<label for="language"><c:out value="${ui['fortune.language']}"/><select id="language" name="language" required><option value=""><c:out value="${ui['fortune.chooseLanguage']}"/></option>
<option value="zh-CN" ${selectedLanguage == 'zh-CN' ? 'selected' : ''}>简体中文</option><option value="en" ${selectedLanguage == 'en' ? 'selected' : ''}>English</option><option value="ja" ${selectedLanguage == 'ja' ? 'selected' : ''}>日本語</option>
</select></label><button type="submit"><c:out value="${ui['fortune.submit']}"/></button></form><p><a class="button secondary" href="${pageContext.request.contextPath}/dashboard"><c:out value="${ui['fortune.back']}"/></a></p>
</main></body></html>
