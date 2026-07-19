<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="<c:out value='${view.messages.htmlLang}'/>"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title><c:out value="${view.messages.pageTitle}"/></title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head>
<body><main><%@ include file="language-switcher.jspf" %><h1><c:out value="${view.messages.heading}"/></h1><p class="notice"><c:out value="${view.messages.notice}"/></p>
<section class="card"><h2><c:out value="${view.messages.baziTitle}"/></h2><dl>
<dt><c:out value="${view.messages.beijingTimeLabel}"/></dt><dd><c:out value="${view.beijingTime}"/></dd>
<dt><c:out value="${view.messages.zoneLabel}"/></dt><dd><c:out value="${view.zoneDisplay}"/></dd>
<dt><c:out value="${view.messages.yearPillar}"/></dt><dd><c:out value="${view.result.baziResult.yearPillar}"/></dd>
<dt><c:out value="${view.messages.monthPillar}"/></dt><dd><c:out value="${view.result.baziResult.monthPillar}"/></dd>
<dt><c:out value="${view.messages.dayPillar}"/></dt><dd><c:out value="${view.result.baziResult.dayPillar}"/></dd>
<dt><c:out value="${view.messages.hourPillar}"/></dt><dd><c:out value="${view.result.baziResult.hourPillar}"/></dd>
<dt><c:out value="${view.messages.combinedBazi}"/></dt><dd><c:out value="${view.result.baziResult.combinedBazi}"/></dd>
<dt><c:out value="${view.messages.resultType}"/></dt><dd><c:out value="${view.mockStatus}"/></dd></dl></section>
<section class="card"><h2><c:out value="${view.fortuneHeading}"/></h2>
<p><strong><c:out value="${view.messages.categoryLabel}"/>:</strong> <c:out value="${view.category}"/></p>
<h3><c:out value="${view.messages.poemLabel}"/></h3><p class="poem"><c:out value="${view.result.fortune.text}"/></p></section>
<section class="card"><h2><c:out value="${view.messages.interpretationTitle}"/></h2>
<p><strong><c:out value="${view.messages.languageLabel}"/>:</strong> <c:out value="${view.result.responseLanguage.code}"/></p>
<h3><c:out value="${view.messages.summary}"/></h3><p><c:out value="${view.result.interpretation.summary}"/></p>
<h3><c:out value="${view.messages.selectedInterests}"/></h3><ul><c:forEach var="interest" items="${view.interests}">
<li><strong><c:out value="${interest.label}"/>:</strong> <c:out value="${interest.interpretation}"/></li></c:forEach></ul>
<h3><c:out value="${view.messages.practicalAdvice}"/></h3><p><c:out value="${view.result.interpretation.practicalAdvice}"/></p>
<h3><c:out value="${view.messages.disclaimer}"/></h3><p><c:out value="${view.result.interpretation.disclaimer}"/></p></section>
<div class="actions"><a class="button" href="${pageContext.request.contextPath}/fortune"><c:out value="${view.messages.generateAgain}"/></a>
<a class="button secondary" href="${pageContext.request.contextPath}/dashboard"><c:out value="${view.messages.backDashboard}"/></a></div>
</main></body></html>
