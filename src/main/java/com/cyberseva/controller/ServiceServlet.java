package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.model.Service;
import com.cyberseva.model.ServiceRequiredDocument;
import com.cyberseva.security.InputValidator;
import com.cyberseva.service.ServiceCatalogService;
import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Serves dynamic service catalog pages and JSON document checklist endpoint (/services?format=json&id=X).
 */
@WebServlet(urlPatterns = {"/services", "/service-details"})
public class ServiceServlet extends HttpServlet {
    private final ServiceCatalogService catalogService = new ServiceCatalogService();
    private final Gson gson = new Gson();

    private record DocChecklistItem(
            long id,
            String documentCode,
            String documentName,
            boolean mandatory,
            String allowedTypes,
            int maxSizeKb,
            String instructions,
            int displayOrder
    ) {
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String servletPath = req.getServletPath();
        String format = req.getParameter("format");

        if ("json".equalsIgnoreCase(format)) {
            long serviceId = InputValidator.requirePositiveLong(req.getParameter("id"), "service ID");
            List<ServiceRequiredDocument> docs = catalogService.getRequiredDocuments(serviceId, true);
            // Project to minimal DTO (avoids exposing internal fields and avoids Java 17 Gson LocalDateTime reflection error)
            List<DocChecklistItem> payload = docs.stream()
                    .map(d -> new DocChecklistItem(
                            d.getId(),
                            d.getDocumentCode(),
                            d.getDocumentName(),
                            d.isMandatory(),
                            d.getAllowedTypes(),
                            d.getMaxSizeKb(),
                            d.getInstructions() != null ? d.getInstructions() : "",
                            d.getDisplayOrder()
                    ))
                    .toList();
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            resp.getWriter().write(gson.toJson(payload));
            return;
        }

        if ("/service-details".equals(servletPath) || req.getParameter("id") != null) {
            try {
                long serviceId = InputValidator.requirePositiveLong(req.getParameter("id"), "service ID");
                Service service = catalogService.getServiceWithDocuments(serviceId, true);
                req.setAttribute("service", service);
                req.getRequestDispatcher("/WEB-INF/views/public/service-details.jsp").forward(req, resp);
            } catch (CyberSevaException ex) {
                req.setAttribute("errorMessage", ex.getMessage());
                resp.setStatus(ex.getHttpStatus());
                req.getRequestDispatcher("/WEB-INF/views/error/404.jsp").forward(req, resp);
            }
            return;
        }

        req.setAttribute("services", catalogService.listActiveServices());
        req.getRequestDispatcher("/WEB-INF/views/public/services.jsp").forward(req, resp);
    }
}
