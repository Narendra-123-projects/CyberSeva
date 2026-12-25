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

@WebServlet(urlPatterns = {"/admin/services"})
public class AdminServiceServlet extends HttpServlet {
    private final ServiceCatalogService catalogService = new ServiceCatalogService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUtil.moveFlashToRequest(req);
        req.setAttribute("services", catalogService.listAllServicesForAdmin());
        req.getRequestDispatcher("/WEB-INF/views/admin/services.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            if ("create".equals(action)) {
                catalogService.createService(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getAdminId(req),
                        SessionUtil.getUserEmail(req),
                        req.getParameter("code"),
                        req.getParameter("name"),
                        req.getParameter("category"),
                        req.getParameter("description"),
                        req.getParameter("eligibilityCriteria"),
                        req.getParameter("instructions"),
                        req.getParameter("serviceFee"),
                        req.getParameter("estimatedDays"),
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, "New service created successfully.");
            } else if ("update".equals(action)) {
                long id = InputValidator.requirePositiveLong(req.getParameter("serviceId"), "service ID");
                boolean active = "true".equalsIgnoreCase(req.getParameter("active")) || "on".equalsIgnoreCase(req.getParameter("active"));
                catalogService.updateService(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getUserEmail(req),
                        id,
                        req.getParameter("name"),
                        req.getParameter("category"),
                        req.getParameter("description"),
                        req.getParameter("eligibilityCriteria"),
                        req.getParameter("instructions"),
                        req.getParameter("serviceFee"),
                        req.getParameter("estimatedDays"),
                        active,
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, "Service updated successfully.");
            } else if ("toggle".equals(action)) {
                long id = InputValidator.requirePositiveLong(req.getParameter("serviceId"), "service ID");
                boolean active = "true".equalsIgnoreCase(req.getParameter("active"));
                catalogService.toggleServiceActive(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getUserEmail(req),
                        id,
                        active,
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, active ? "Service activated." : "Service deactivated.");
            }
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/admin/services");
    }
}
