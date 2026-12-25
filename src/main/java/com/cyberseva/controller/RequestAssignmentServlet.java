package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.model.RequestStatus;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.ServiceRequestService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/requests/assign", "/admin/requests/status"})
public class RequestAssignmentServlet extends HttpServlet {
    private final ServiceRequestService requestService = new ServiceRequestService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        long requestId;
        try {
            requestId = InputValidator.requirePositiveLong(req.getParameter("requestId"), "request ID");
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
            resp.sendRedirect(req.getContextPath() + "/admin/requests");
            return;
        }

        try {
            if ("/admin/requests/assign".equals(path)) {
                long cafeId = InputValidator.requirePositiveLong(req.getParameter("cafeId"), "cyber café ID");
                requestService.assignToCafe(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getAdminId(req),
                        SessionUtil.getUserEmail(req),
                        requestId,
                        cafeId,
                        req.getParameter("remarks"),
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, "Request assigned to the selected approved cyber café.");
            } else {
                RequestStatus status = RequestStatus.valueOf(req.getParameter("status").toUpperCase());
                requestService.updateAdminStatus(
                        SessionUtil.getUserRole(req),
                        SessionUtil.getUserId(req),
                        SessionUtil.getUserEmail(req),
                        requestId,
                        status,
                        req.getParameter("remarks"),
                        SessionUtil.getClientIp(req),
                        SessionUtil.getUserAgent(req)
                );
                SessionUtil.setFlashSuccess(req, "Request status updated to " + status + ".");
            }
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
        } catch (IllegalArgumentException ex) {
            SessionUtil.setFlashError(req, "Invalid status specified.");
        }
        resp.sendRedirect(req.getContextPath() + "/requests/view?id=" + requestId);
    }
}
