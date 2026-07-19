<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Operation Oracle</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/app.css">
</head>
<body>
<main>
    <h1>Operation Oracle</h1>
    <p>Secure account registration and login are ready.</p>
    <nav class="actions">
        <a class="button" href="${pageContext.request.contextPath}/register">Create account</a>
        <a class="button secondary" href="${pageContext.request.contextPath}/login">Sign in</a>
        <a href="${pageContext.request.contextPath}/health">Health check</a>
    </nav>
</main>
</body>
</html>
