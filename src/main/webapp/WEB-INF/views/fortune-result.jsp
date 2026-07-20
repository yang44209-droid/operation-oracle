<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="<c:out value='${view.messages.htmlLang}'/>">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${view.messages.pageTitle}"/></title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>

  <!-- ====== Navigation ====== -->
  <nav class="navbar-oracle">
    <a class="navbar-brand" href="${pageContext.request.contextPath}/dashboard">🔮 Operation Oracle</a>
    <div class="navbar-right">
      <span class="provider-badge">
        <c:out value="${view.mockStatus}"/>
      </span>
    </div>
  </nav>

  <main>
    <%@ include file="language-switcher.jspf" %>

    <h1>⚛ <c:out value="${view.messages.heading}"/></h1>
    <p class="notice"><c:out value="${view.messages.notice}"/></p>

    <!-- ====== BaZi card ====== -->
    <section class="card-oracle animate-fade-in">
      <h2>📅 <c:out value="${view.messages.baziTitle}"/></h2>
      <div class="divider-gold"></div>

      <dl>
        <dt><c:out value="${view.messages.beijingTimeLabel}"/></dt>
        <dd><c:out value="${view.beijingTime}"/></dd>

        <dt><c:out value="${view.messages.zoneLabel}"/></dt>
        <dd><c:out value="${view.zoneDisplay}"/></dd>
      </dl>

      <!-- Four pillars grid -->
      <div class="bazi-grid" style="margin-top:1rem;">
        <div class="bazi-pillar">
          <dt><c:out value="${view.messages.yearPillar}"/></dt>
          <dd><c:out value="${view.result.baziResult.yearPillar}"/></dd>
        </div>
        <div class="bazi-pillar">
          <dt><c:out value="${view.messages.monthPillar}"/></dt>
          <dd><c:out value="${view.result.baziResult.monthPillar}"/></dd>
        </div>
        <div class="bazi-pillar">
          <dt><c:out value="${view.messages.dayPillar}"/></dt>
          <dd><c:out value="${view.result.baziResult.dayPillar}"/></dd>
        </div>
        <div class="bazi-pillar">
          <dt><c:out value="${view.messages.hourPillar}"/></dt>
          <dd><c:out value="${view.result.baziResult.hourPillar}"/></dd>
        </div>
      </div>

      <dl>
        <dt><c:out value="${view.messages.combinedBazi}"/></dt>
        <dd style="color:var(--gold);letter-spacing:2px;font-size:1.1rem;">
          <c:out value="${view.result.baziResult.combinedBazi}"/>
        </dd>

        <dt><c:out value="${view.messages.resultType}"/></dt>
        <dd><c:out value="${view.mockStatus}"/></dd>
      </dl>
    </section>

    <!-- ====== Fortune card ====== -->
    <section class="card-oracle animate-fade-in">
      <h2><c:out value="${view.fortuneHeading}"/></h2>
      <div class="divider-gold"></div>

      <div style="text-align:center;margin-bottom:1rem;">
        <strong style="color:var(--gold);"><c:out value="${view.messages.categoryLabel}"/>:</strong>
        <span class="badge-fortune ${view.result.fortune.level.name() == 'GOOD' ? 'badge-good' : view.result.fortune.level.name() == 'BAD' ? 'badge-bad' : 'badge-medium'}"><c:out value="${view.category}"/></span>
      </div>

      <h3 style="text-align:center;"><c:out value="${view.messages.poemLabel}"/></h3>
      <p class="poem"><c:out value="${view.result.fortune.text}"/></p>
    </section>

    <!-- ====== Interpretation card ====== -->
    <section class="card-oracle animate-fade-in">
      <h2>🤖 <c:out value="${view.messages.interpretationTitle}"/></h2>
      <div class="divider-gold"></div>

      <p>
        <strong><c:out value="${view.messages.languageLabel}"/>:</strong>
        <c:out value="${view.result.responseLanguage.code}"/>
      </p>

      <div class="interpretation-card">
        <h3>📝 <c:out value="${view.messages.summary}"/></h3>
        <p style="color:#ccc;line-height:1.8;overflow-wrap:anywhere;word-break:break-word;">
          <c:out value="${view.result.interpretation.summary}"/>
        </p>
      </div>

      <div class="interpretation-card">
        <h3>🎯 <c:out value="${view.messages.selectedInterests}"/></h3>
        <ul class="interest-interpretations">
          <c:forEach var="interest" items="${view.interests}">
            <li>
              <strong><c:out value="${interest.label}"/>:</strong>
              <c:out value="${interest.interpretation}"/>
            </li>
          </c:forEach>
        </ul>
      </div>

      <div class="interpretation-card">
        <h3>💡 <c:out value="${view.messages.practicalAdvice}"/></h3>
        <p style="color:#ccc;line-height:1.8;overflow-wrap:anywhere;word-break:break-word;">
          <c:out value="${view.result.interpretation.practicalAdvice}"/>
        </p>
      </div>

      <div class="interpretation-card">
        <h3>⚠️ <c:out value="${view.messages.disclaimer}"/></h3>
        <p style="color:#999;font-size:0.9rem;line-height:1.7;">
          <c:out value="${view.result.interpretation.disclaimer}"/>
        </p>
      </div>
    </section>

    <div class="actions" style="justify-content:center;">
      <a class="button" href="${pageContext.request.contextPath}/fortune">
        🔄 <c:out value="${view.messages.generateAgain}"/>
      </a>
      <a class="button secondary" href="${pageContext.request.contextPath}/dashboard">
        ← <c:out value="${view.messages.backDashboard}"/>
      </a>
    </div>
  </main>

  <footer>
    <small>Operation Oracle · TBL 2026 ©</small>
  </footer>

</body>
</html>
