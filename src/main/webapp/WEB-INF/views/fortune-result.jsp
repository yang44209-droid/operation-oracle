<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Fortune Result - Operation Oracle</title><link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css"></head>
<body><main><h1>Your Fortune</h1><p class="notice">Mock result — for education and entertainment only.</p>
<section class="card"><h2>BaZi snapshot</h2><dl>
<dt><c:choose><c:when test="${result.responseLanguage.code == 'zh-CN'}">北京时间</c:when><c:when test="${result.responseLanguage.code == 'ja'}">北京時間</c:when><c:otherwise>Beijing Time</c:otherwise></c:choose></dt><dd><c:out value="${result.baziResult.beijingBirthTime.dateTime}"/></dd>
<dt>Year pillar</dt><dd><c:out value="${result.baziResult.yearPillar}"/></dd><dt>Month pillar</dt><dd><c:out value="${result.baziResult.monthPillar}"/></dd>
<dt>Day pillar</dt><dd><c:out value="${result.baziResult.dayPillar}"/></dd><dt>Hour pillar</dt><dd><c:out value="${result.baziResult.hourPillar}"/></dd>
<dt>Combined BaZi</dt><dd><c:out value="${result.baziResult.combinedBazi}"/></dd><dt>Mock</dt><dd><c:out value="${result.mock}"/></dd></dl></section>
<section class="card"><h2>Fortune No. <c:out value="${result.fortune.number}"/></h2><p><strong>Category:</strong> <c:out value="${result.fortune.level}"/></p>
<p class="poem"><c:out value="${result.fortune.text}"/></p></section>
<section class="card"><h2>Interpretation</h2><p><strong>Language:</strong> <c:out value="${result.responseLanguage.code}"/></p>
<p><c:out value="${result.interpretation.summary}"/></p><h3>Selected interests</h3><ul>
<c:forEach var="interest" items="${result.interests}"><li><strong><c:out value="${interest.code}"/>:</strong> <c:out value="${result.interpretation.interestInterpretations[interest]}"/></li></c:forEach></ul>
<h3>Practical advice</h3><p><c:out value="${result.interpretation.practicalAdvice}"/></p><h3>Disclaimer</h3><p><c:out value="${result.interpretation.disclaimer}"/></p></section>
<div class="actions"><a class="button" href="${pageContext.request.contextPath}/fortune">Draw again</a><a class="button secondary" href="${pageContext.request.contextPath}/dashboard">Back to Dashboard</a></div>
</main></body></html>
