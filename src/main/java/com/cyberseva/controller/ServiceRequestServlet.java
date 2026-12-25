package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.model.Acknowledgement;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.model.Role;
import com.cyberseva.model.Service;
import com.cyberseva.model.ServiceRequest;
import com.cyberseva.model.ServiceRequiredDocument;
import com.cyberseva.model.UploadedDocument;
import com.cyberseva.security.CsrfTokenUtil;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.AcknowledgementService;
import com.cyberseva.service.CafeService;
import com.cyberseva.service.DocumentService;
import com.cyberseva.service.ServiceCatalogService;
import com.cyberseva.service.ServiceRequestService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Handles creating service requests with dynamic required documents (multipart),
 * viewing authorized request details across all 3 roles, and café status updates.
 */
@WebServlet(urlPatterns = {
        "/customer/requests/new",
        "/customer/requests",
        "/admin/requests",
        "/cafe/requests",
        "/requests/view"
})
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024,
        maxFileSize = 5 * 1024 * 1024,
        maxRequestSize = 25 * 1024 * 1024
)
public class ServiceRequestServlet extends HttpServlet {
    private final ServiceCatalogService catalogService = new ServiceCatalogService();
    private final ServiceRequestService requestService = new ServiceRequestService();
    private final DocumentService documentService = new DocumentService();
    private final AcknowledgementService ackService = new AcknowledgementService();
    private final CafeService cafeService = new CafeService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        Role role = SessionUtil.getUserRole(req);
        String path = req.getServletPath();

        if (role == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            if ("/customer/requests/new".equals(path)) {
                List<Service> services = catalogService.listActiveServices();
                req.setAttribute("services", services);
                String svcParam = req.getParameter("serviceId");
                if (svcParam != null && !svcParam.isBlank()) {
                    long serviceId = InputValidator.requirePositiveLong(svcParam, "service ID");
                    req.setAttribute("selectedService", catalogService.getServiceWithDocuments(serviceId, true));
                } else if (!services.isEmpty()) {
                    req.setAttribute("selectedService", services.get(0));
                }
                req.getRequestDispatcher("/WEB-INF/views/customer/new-request.jsp").forward(req, resp);
                return;
            }

            if ("/requests/view".equals(path)) {
                long requestId = InputValidator.requirePositiveLong(req.getParameter("id"), "request ID");
                Long customerId = SessionUtil.getCustomerId(req);
                Long cafeId = SessionUtil.getCafeId(req);

                ServiceRequest sr = requestService.getAuthorizedRequest(requestId, role, customerId, cafeId);
                List<UploadedDocument> docs = documentService.listForRequest(requestId, role, customerId, cafeId);
                List<ServiceRequiredDocument> requiredDocs = catalogService.getRequiredDocuments(sr.getServiceId(), true);
                Optional<Acknowledgement> ack = ackService.findForRequest(requestId, role, customerId, cafeId);

                req.setAttribute("serviceRequest", sr);
                req.setAttribute("documents", docs);
                req.setAttribute("requiredDocs", requiredDocs);
                req.setAttribute("acknowledgement", ack.orElse(null));
                if (role == Role.ADMIN) {
                    req.setAttribute("approvedCafes", cafeService.listApproved());
                }
                req.getRequestDispatcher("/WEB-INF/views/common/request-detail.jsp").forward(req, resp);
                return;
            }

            if ("/customer/requests".equals(path)) {
                req.setAttribute("requests", requestService.listForCustomer(SessionUtil.getCustomerId(req)));
                req.getRequestDispatcher("/WEB-INF/views/customer/requests.jsp").forward(req, resp);
                return;
            }

            if ("/admin/requests".equals(path)) {
                String statusRaw = req.getParameter("status");
                RequestStatus filter = null;
                if (statusRaw != null && !statusRaw.isBlank()) {
                    try {
                        filter = RequestStatus.valueOf(statusRaw.toUpperCase());
                    } catch (IllegalArgumentException ignored) {
                        filter = null;
                    }
                }
                req.setAttribute("filterStatus", filter != null ? filter.name() : "");
                req.setAttribute("requests", requestService.listAllForAdmin(filter));
                req.setAttribute("approvedCafes", cafeService.listApproved());
                req.getRequestDispatcher("/WEB-INF/views/admin/requests.jsp").forward(req, resp);
                return;
            }

            if ("/cafe/requests".equals(path)) {
                req.setAttribute("requests", requestService.listForCafe(SessionUtil.getCafeId(req)));
                req.getRequestDispatcher("/WEB-INF/views/cafe/requests.jsp").forward(req, resp);
            }
        } catch (CyberSevaException ex) {
            req.setAttribute("errorMessage", ex.getMessage());
            resp.setStatus(ex.getHttpStatus());
            String errView = ex.getHttpStatus() == 403 ? "/WEB-INF/views/error/403.jsp" : "/WEB-INF/views/error/404.jsp";
            req.getRequestDispatcher(errView).forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        Role role = SessionUtil.getUserRole(req);
        if (role == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        if ("/customer/requests/new".equals(path)) {
            // Mandatory CSRF check after multipart form parsing
            CsrfTokenUtil.requireValidToken(req);
            if (role != Role.CUSTOMER) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            handleNewRequest(req, resp);
            return;
        }

        if ("/cafe/requests".equals(path)) {
            // Café owner updates processing status (ASSIGNED -> IN_PROGRESS -> COMPLETED/REJECTED)
            if (role != Role.CAFE_OWNER) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            try {
                long requestId = InputValidator.requirePositiveLong(req.getParameter("requestId"), "request ID");
                RequestStatus status = RequestStatus.valueOf(req.getParameter("status").toUpperCase());
                String remarks = req.getParameter("remarks");
                requestService.updateCafeStatus(role, SessionUtil.getUserId(req), SessionUtil.getCafeId(req),
                        SessionUtil.getUserEmail(req), requestId, status, remarks,
                        SessionUtil.getClientIp(req), SessionUtil.getUserAgent(req));
                SessionUtil.setFlashSuccess(req, "Request status updated to " + status + ".");
                resp.sendRedirect(req.getContextPath() + "/requests/view?id=" + requestId);
            } catch (Exception ex) {
                SessionUtil.setFlashError(req, ex instanceof CyberSevaException ? ex.getMessage() : "Invalid status update.");
                resp.sendRedirect(req.getContextPath() + "/cafe/requests");
            }
        }
    }

    private void handleNewRequest(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            long serviceId = InputValidator.requirePositiveLong(req.getParameter("serviceId"), "service ID");
            String notes = req.getParameter("customerNotes");
            List<ServiceRequiredDocument> checklist = catalogService.getRequiredDocuments(serviceId, true);

            Map<Long, ServiceRequestService.UploadPayload> uploads = new HashMap<>();
            for (ServiceRequiredDocument doc : checklist) {
                Part part = req.getPart("doc_" + doc.getId());
                if (part != null && part.getSize() > 0 && part.getSubmittedFileName() != null
                        && !part.getSubmittedFileName().isBlank()) {
                    uploads.put(doc.getId(), new ServiceRequestService.UploadPayload(
                            doc.getId(),
                            part.getSubmittedFileName(),
                            part.getContentType(),
                            part.getInputStream()
                    ));
                }
            }

            long requestId = requestService.submitRequest(
                    SessionUtil.getCustomerId(req),
                    SessionUtil.getUserId(req),
                    SessionUtil.getUserEmail(req),
                    serviceId,
                    notes,
                    uploads,
                    SessionUtil.getClientIp(req),
                    SessionUtil.getUserAgent(req)
            );
            SessionUtil.setFlashSuccess(req, "Service request submitted successfully! Your documents have been stored securely.");
            resp.sendRedirect(req.getContextPath() + "/requests/view?id=" + requestId);
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
            String svc = req.getParameter("serviceId");
            String suffix = (svc != null && svc.matches("^[0-9]+$")) ? "?serviceId=" + svc : "";
            resp.sendRedirect(req.getContextPath() + "/customer/requests/new" + suffix);
        } catch (ServletException ex) {
            SessionUtil.setFlashError(req, "Upload failed or exceeded maximum permitted request size.");
            resp.sendRedirect(req.getContextPath() + "/customer/requests/new");
        }
    }
}
