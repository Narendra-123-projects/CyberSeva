<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Request ${serviceRequest.requestNumber}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
    <div>
        <h1 class="h3 fw-bold mb-1">
            Request <span class="cs-mono"><c:out value="${serviceRequest.requestNumber}"/></span>
        </h1>
        <p class="text-muted mb-0"><c:out value="${serviceRequest.serviceName}"/></p>
    </div>
    <span class="cs-badge cs-badge-${serviceRequest.status} fs-6"><c:out value="${serviceRequest.status}"/></span>
</div>

<div class="row g-4">
    <div class="col-lg-8">
        <!-- Request Info -->
        <div class="cs-card p-4 mb-4">
            <h2 class="h5 fw-bold mb-3">Request Overview</h2>
            <dl class="row small mb-0">
                <dt class="col-sm-4 text-muted">Customer</dt>
                <dd class="col-sm-8"><c:out value="${serviceRequest.customerName}"/> (<c:out value="${serviceRequest.customerEmail}"/>, <c:out value="${serviceRequest.customerMobile}"/>)</dd>
                <dt class="col-sm-4 text-muted">Submitted On</dt>
                <dd class="col-sm-8"><c:out value="${serviceRequest.createdAt}"/></dd>
                <dt class="col-sm-4 text-muted">Customer Notes</dt>
                <dd class="col-sm-8"><c:out value="${not empty serviceRequest.customerNotes ? serviceRequest.customerNotes : 'None'}"/></dd>
                <dt class="col-sm-4 text-muted">Assigned Cyber Café</dt>
                <dd class="col-sm-8">
                    <c:choose>
                        <c:when test="${not empty serviceRequest.assignedCafeName}">
                            <strong><c:out value="${serviceRequest.assignedCafeName}"/></strong> &mdash;
                            <c:out value="${serviceRequest.assignedCafeAddress}"/>, <c:out value="${serviceRequest.assignedCafeCity}"/>
                            (Mob: <c:out value="${serviceRequest.assignedCafeMobile}"/>)
                        </c:when>
                        <c:otherwise><span class="text-muted">Not yet assigned</span></c:otherwise>
                    </c:choose>
                </dd>
                <c:if test="${not empty serviceRequest.adminRemarks}">
                    <dt class="col-sm-4 text-muted">Admin Remarks</dt>
                    <dd class="col-sm-8"><c:out value="${serviceRequest.adminRemarks}"/></dd>
                </c:if>
                <c:if test="${not empty serviceRequest.cafeRemarks}">
                    <dt class="col-sm-4 text-muted">Café Remarks</dt>
                    <dd class="col-sm-8"><c:out value="${serviceRequest.cafeRemarks}"/></dd>
                </c:if>
                <c:if test="${not empty serviceRequest.retentionExpiresAt}">
                    <dt class="col-sm-4 text-muted">Document Retention Expiry</dt>
                    <dd class="col-sm-8 text-warning-emphasis"><c:out value="${serviceRequest.retentionExpiresAt}"/></dd>
                </c:if>
            </dl>
        </div>

        <!-- Uploaded Documents -->
        <div class="cs-card p-4 mb-4">
            <h2 class="h5 fw-bold mb-3">Authorized Uploaded Documents</h2>
            <div class="table-responsive">
                <table class="table table-hover align-middle small">
                    <thead class="table-light">
                    <tr>
                        <th>Requirement</th>
                        <th>File</th>
                        <th>Size</th>
                        <th>Access Expires</th>
                        <th>Action</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="doc" items="${documents}">
                        <tr>
                            <td class="fw-semibold"><c:out value="${not empty doc.requiredDocumentName ? doc.requiredDocumentName : 'Supplemental'}"/></td>
                            <td>
                                <c:out value="${doc.originalFilenameSanitized}"/>
                                <div class="text-muted cs-mono" title="SHA-256">SHA256: <c:out value="${doc.sha256Checksum}"/></div>
                            </td>
                            <td><c:out value="${doc.fileSizeBytes / 1024}"/> KB</td>
                            <td><c:out value="${doc.accessExpiresAt}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${doc.deleted}">
                                        <span class="badge bg-secondary">Purged (Retention)</span>
                                    </c:when>
                                    <c:when test="${doc.expired}">
                                        <span class="badge bg-warning text-dark">Expired</span>
                                    </c:when>
                                    <c:otherwise>
                                        <a href="<c:url value='/documents/download?id=${doc.id}'/>" class="btn btn-outline-primary btn-sm">Download</a>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty documents}">
                        <tr><td colspan="5" class="text-center text-muted">No documents uploaded yet.</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>

            <c:if test="${sessionScope.authUserRole == 'CUSTOMER' && serviceRequest.status != 'COMPLETED' && serviceRequest.status != 'REJECTED'}">
                <hr>
                <h3 class="h6 fw-bold mb-2">Upload Additional Document</h3>
                <form method="post" action="<c:url value='/documents/upload'/>" enctype="multipart/form-data" class="row g-2 align-items-end">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="requestId" value="${serviceRequest.id}">
                    <div class="col-md-4">
                        <label class="form-label small">Document Type</label>
                        <select class="form-select form-select-sm" name="requiredDocumentId">
                            <option value="">Supplemental / Other</option>
                            <c:forEach var="rd" items="${requiredDocs}">
                                <option value="${rd.id}"><c:out value="${rd.documentName}"/></option>
                            </c:forEach>
                        </select>
                    </div>
                    <div class="col-md-5">
                        <label class="form-label small">File (PDF, JPG, PNG)</label>
                        <input type="file" class="form-control form-control-sm" name="documentFile" required accept=".pdf,.jpg,.jpeg,.png">
                    </div>
                    <div class="col-md-3">
                        <button type="submit" class="btn btn-primary btn-sm w-100">Upload Securely</button>
                    </div>
                </form>
            </c:if>
        </div>

        <!-- Acknowledgement Section -->
        <div class="cs-card p-4">
            <h2 class="h5 fw-bold mb-3">Acknowledgement</h2>
            <c:choose>
                <c:when test="${not empty acknowledgement}">
                    <dl class="row small mb-3">
                        <dt class="col-sm-4 text-muted">Reference Number</dt>
                        <dd class="col-sm-8 cs-mono fw-semibold"><c:out value="${acknowledgement.referenceNumber}"/></dd>
                        <dt class="col-sm-4 text-muted">Uploaded By Café</dt>
                        <dd class="col-sm-8"><c:out value="${acknowledgement.cafeName}"/></dd>
                        <dt class="col-sm-4 text-muted">Uploaded At</dt>
                        <dd class="col-sm-8"><c:out value="${acknowledgement.uploadedAt}"/></dd>
                        <dt class="col-sm-4 text-muted">Remarks</dt>
                        <dd class="col-sm-8"><c:out value="${not empty acknowledgement.remarks ? acknowledgement.remarks : 'None'}"/></dd>
                    </dl>
                    <a href="<c:url value='/acknowledgements/download?id=${acknowledgement.id}'/>" class="btn btn-success">
                        Download Acknowledgement (<c:out value="${acknowledgement.originalFilenameSanitized}"/>)
                    </a>
                </c:when>
                <c:otherwise>
                    <p class="text-muted small mb-0">No acknowledgement has been uploaded yet.</p>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <div class="col-lg-4">
        <!-- Admin Actions -->
        <c:if test="${sessionScope.authUserRole == 'ADMIN'}">
            <div class="cs-card p-4 mb-4">
                <h2 class="h6 fw-bold mb-3">Admin Review &amp; Status</h2>
                <form method="post" action="<c:url value='/admin/requests/status'/>" class="mb-3">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="requestId" value="${serviceRequest.id}">
                    <div class="mb-2">
                        <label class="form-label small fw-semibold">Update Status</label>
                        <select name="status" class="form-select form-select-sm" required>
                            <option value="UNDER_REVIEW">UNDER_REVIEW</option>
                            <option value="APPROVED">APPROVED</option>
                            <option value="REJECTED">REJECTED</option>
                        </select>
                    </div>
                    <div class="mb-2">
                        <textarea name="remarks" class="form-control form-control-sm" rows="2" placeholder="Remarks"></textarea>
                    </div>
                    <button type="submit" class="btn btn-outline-primary btn-sm w-100">Update Status</button>
                </form>

                <c:if test="${serviceRequest.status != 'COMPLETED' && serviceRequest.status != 'REJECTED' && serviceRequest.status != 'IN_PROGRESS'}">
                    <hr>
                    <h3 class="h6 fw-bold mb-2">Assign to Approved Cyber Café</h3>
                    <form method="post" action="<c:url value='/admin/requests/assign'/>">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="requestId" value="${serviceRequest.id}">
                        <div class="mb-2">
                            <select name="cafeId" class="form-select form-select-sm" required>
                                <option value="">Select Approved Café...</option>
                                <c:forEach var="c" items="${approvedCafes}">
                                    <option value="${c.id}"><c:out value="${c.cafeName}"/> (<c:out value="${c.city}"/>)</option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="mb-2">
                            <textarea name="remarks" class="form-control form-control-sm" rows="2" placeholder="Assignment instructions"></textarea>
                        </div>
                        <button type="submit" class="btn btn-primary btn-sm w-100">Assign Request</button>
                    </form>
                </c:if>
            </div>
        </c:if>

        <!-- Café Actions -->
        <c:if test="${sessionScope.authUserRole == 'CAFE_OWNER' && serviceRequest.status != 'COMPLETED' && serviceRequest.status != 'REJECTED'}">
            <div class="cs-card p-4 mb-4">
                <h2 class="h6 fw-bold mb-3">Update Processing Status</h2>
                <form method="post" action="<c:url value='/cafe/requests'/>" class="mb-3">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="requestId" value="${serviceRequest.id}">
                    <div class="mb-2">
                        <select name="status" class="form-select form-select-sm" required>
                            <c:if test="${serviceRequest.status == 'ASSIGNED'}">
                                <option value="IN_PROGRESS">IN_PROGRESS</option>
                            </c:if>
                            <c:if test="${serviceRequest.status == 'IN_PROGRESS'}">
                                <option value="COMPLETED">COMPLETED</option>
                                <option value="REJECTED">REJECTED</option>
                            </c:if>
                        </select>
                    </div>
                    <div class="mb-2">
                        <textarea name="remarks" class="form-control form-control-sm" rows="2" placeholder="Processing notes"></textarea>
                    </div>
                    <button type="submit" class="btn btn-primary btn-sm w-100">Save Status</button>
                </form>

                <c:if test="${empty acknowledgement}">
                    <hr>
                    <h3 class="h6 fw-bold mb-2">Upload Acknowledgement &amp; Complete</h3>
                    <form method="post" action="<c:url value='/acknowledgements/upload'/>" enctype="multipart/form-data">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="requestId" value="${serviceRequest.id}">
                        <div class="mb-2">
                            <label class="form-label small fw-semibold">Reference Number *</label>
                            <input type="text" name="referenceNumber" class="form-control form-control-sm" required maxlength="100" placeholder="ACK-2026-001">
                        </div>
                        <div class="mb-2">
                            <label class="form-label small fw-semibold">Acknowledgement File (PDF/JPG/PNG) *</label>
                            <input type="file" name="ackFile" class="form-control form-control-sm" required accept=".pdf,.jpg,.jpeg,.png">
                        </div>
                        <div class="mb-2">
                            <textarea name="remarks" class="form-control form-control-sm" rows="2" placeholder="Completion remarks"></textarea>
                        </div>
                        <button type="submit" class="btn btn-success btn-sm w-100">Upload &amp; Mark Completed</button>
                    </form>
                </c:if>
            </div>
        </c:if>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
