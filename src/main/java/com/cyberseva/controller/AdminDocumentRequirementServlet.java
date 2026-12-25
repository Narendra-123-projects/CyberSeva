package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.ServiceCatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/service-documents"})
public class AdminDocumentRequirementServlet extends HttpServlet {
    private final ServiceCatalogService catalogService = new ServiceCatalogService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        try {
            long serviceId = InputValidator.requirePositiveLong(req.getParameter("serviceId"), "service ID");
            req.setAttribute("service", catalogService.getServiceWithDocuments(serviceId, false));
            req.getRequestDispatcher("/WEB-INF/views/admin/service-documents.jsp").forward(req, resp);
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
            resp.sendRedirect(req.getContextPath() + "/admin/services");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        long serviceId = InputValidator.requirePositiveLong(req.getParameter("serviceId"), "service ID");

        try {
            if ("add".equals(action)) {
                boolean mandatory = "true".equalsIgnoreCase(req.getParameter("mandatory"))
                        || "on".equalsIgnoreCase(req.getParameter("mandatory"));
                catalogService.addRequiredDocument(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getUserEmail(req),
                        serviceId,
                        req.getParameter("documentCode"),
                        req.getParameter("documentName"),
                        mandatory,
                        req.getParameter("allowedTypes"),
                        req.getParameter("maxSizeKb"),
                        req.getParameter("instructions"),
                        req.getParameter("displayOrder"),
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, "Document requirement added.");
            } else if ("update".equals(action)) {
                long docId = InputValidator.requirePositiveLong(req.getParameter("docId"), "document requirement ID");
                boolean mandatory = "true".equalsIgnoreCase(req.getParameter("mandatory"))
                        || "on".equalsIgnoreCase(req.getParameter("mandatory"));
                boolean active = "true".equalsIgnoreCase(req.getParameter("active"))
                        || "on".equalsIgnoreCase(req.getParameter("active"));
                catalogService.updateRequiredDocument(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getUserEmail(req),
                        docId,
                        req.getParameter("documentName"),
                        mandatory,
                        req.getParameter("allowedTypes"),
                        req.getParameter("maxSizeKb"),
                        req.getParameter("instructions"),
                        req.getParameter("displayOrder"),
                        active,
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, "Document requirement updated.");
            } else if ("toggle".equals(action)) {
                long docId = InputValidator.requirePositiveLong(req.getParameter("docId"), "document requirement ID");
                boolean active = "true".equalsIgnoreCase(req.getParameter("active"));
                catalogService.toggleRequiredDocument(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getUserEmail(req),
                        docId,
                        active,
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, active ? "Requirement activated." : "Requirement deactivated.");
            }
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/admin/service-documents?serviceId=" + serviceId);
    }
}
