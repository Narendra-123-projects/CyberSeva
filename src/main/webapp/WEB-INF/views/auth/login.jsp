<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Sign In"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="row justify-content-center">
    <div class="col-md-6 col-lg-5">
        <div class="cs-card p-4">
            <ul class="nav nav-pills nav-fill mb-4">
                <li class="nav-item">
                    <a class="nav-link ${portal == 'customer' ? 'active' : ''}" href="<c:url value='/login?portal=customer'/>">Customer</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${portal == 'cafe' ? 'active' : ''}" href="<c:url value='/login?portal=cafe'/>">Cyber Café</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${portal == 'admin' ? 'active' : ''}" href="<c:url value='/login?portal=admin'/>">Admin</a>
                </li>
            </ul>

            <h1 class="h4 fw-bold text-center mb-1">
                <c:choose>
                    <c:when test="${portal == 'admin'}">Administrator Sign In</c:when>
                    <c:when test="${portal == 'cafe'}">Cyber Café Owner Sign In</c:when>
                    <c:otherwise>Customer Sign In</c:otherwise>
                </c:choose>
            </h1>
            <p class="text-muted text-center small mb-4">Protected with BCrypt hashing, rate limiting &amp; CSRF tokens.</p>

            <c:set var="formAction" value="/login?portal=${portal}"/>
            <form method="post" action="<c:url value='${formAction}'/>" autocomplete="off">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <div class="mb-3">
                    <label for="email" class="form-label fw-semibold">Email Address</label>
                    <input type="email" class="form-control" id="email" name="email" required maxlength="150"
                           value="<c:out value='${emailValue}'/>" placeholder="you@example.com">
                </div>
                <div class="mb-3">
                    <label for="password" class="form-label fw-semibold">Password</label>
                    <input type="password" class="form-control" id="password" name="password" required maxlength="72"
                           autocomplete="current-password">
                </div>
                <button type="submit" class="btn btn-primary w-100 py-2 fw-semibold">Sign In Securely</button>
            </form>

            <div class="text-center mt-3 small">
                <c:if test="${portal == 'customer'}">
                    New customer? <a href="<c:url value='/register'/>">Create an account</a>
                </c:if>
                <c:if test="${portal == 'cafe'}">
                    New cyber café owner? <a href="<c:url value='/cafe-register'/>">Register your cyber café</a>
                </c:if>
            </div>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
