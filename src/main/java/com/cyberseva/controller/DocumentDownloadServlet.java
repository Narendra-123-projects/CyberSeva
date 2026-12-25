package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.OutputEncoder;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.DocumentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;

/**
 * Authenticated, IDOR-protected document download endpoint.
 * Never exposes filesystem paths; streams bytes safely with attachment disposition & nosniff.
 */
@WebServlet(urlPatterns = {"/documents/download"})
public class DocumentDownloadServlet extends HttpServlet {
    private final DocumentService documentService = new DocumentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long documentId = InputValidator.requirePositiveLong(req.getParameter("id"), "document ID");
            DocumentService.DownloadBundle bundle = documentService.authorizeAndLocate(
                    documentId,
                    SessionUtil.getUserRole(req),
                    SessionUtil.getUserId(req),
                    SessionUtil.getUserEmail(req),
                    SessionUtil.getCustomerId(req),
                    SessionUtil.getCafeId(req),
                    SessionUtil.getClientIp(req),
                    SessionUtil.getUserAgent(req)
            );

            String safeName = OutputEncoder.sanitizeDisplayFilename(bundle.metadata().getOriginalFilenameSanitized());
            resp.setContentType(bundle.metadata().getContentType());
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + safeName + "\"");
            resp.setHeader("X-Content-Type-Options", "nosniff");
            resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            resp.setContentLengthLong(Files.size(bundle.safeFilePath()));

            try (InputStream in = Files.newInputStream(bundle.safeFilePath());
                 OutputStream out = resp.getOutputStream()) {
                in.transferTo(out);
            }
        } catch (CyberSevaException ex) {
            req.setAttribute("errorMessage", ex.getMessage());
            resp.setStatus(ex.getHttpStatus());
            String view = ex.getHttpStatus() == 403 ? "/WEB-INF/views/error/403.jsp" : "/WEB-INF/views/error/404.jsp";
            req.getRequestDispatcher(view).forward(req, resp);
        }
    }
}
