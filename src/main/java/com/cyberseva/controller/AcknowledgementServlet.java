package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.security.CsrfTokenUtil;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.OutputEncoder;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.AcknowledgementService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;

@WebServlet(urlPatterns = {"/acknowledgements/upload", "/acknowledgements/download"})
@MultipartConfig(
        fileSizeThreshold = 512 * 1024,
        maxFileSize = 5 * 1024 * 1024,
        maxRequestSize = 6 * 1024 * 1024
)
public class AcknowledgementServlet extends HttpServlet {
    private final AcknowledgementService ackService = new AcknowledgementService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long ackId = InputValidator.requirePositiveLong(req.getParameter("id"), "acknowledgement ID");
            AcknowledgementService.AckDownloadBundle bundle = ackService.authorizeAndLocate(
                    ackId,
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

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        CsrfTokenUtil.requireValidToken(req);

        long requestId;
        try {
            requestId = InputValidator.requirePositiveLong(req.getParameter("requestId"), "request ID");
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
            resp.sendRedirect(req.getContextPath() + "/cafe/requests");
            return;
        }

        try {
            Part filePart = req.getPart("ackFile");
            if (filePart == null || filePart.getSize() == 0) {
                throw new CyberSevaException("Please attach the acknowledgement file (PDF, JPG, or PNG).", 400);
            }
            ackService.uploadAcknowledgement(
                    SessionUtil.getUserRole(req),
                    SessionUtil.getUserId(req),
                    SessionUtil.getCafeId(req),
                    SessionUtil.getUserEmail(req),
                    requestId,
                    req.getParameter("referenceNumber"),
                    req.getParameter("remarks"),
                    filePart.getSubmittedFileName(),
                    filePart.getContentType(),
                    filePart.getInputStream(),
                    SessionUtil.getClientIp(req),
                    SessionUtil.getUserAgent(req)
            );
            SessionUtil.setFlashSuccess(req, "Acknowledgement uploaded and request marked COMPLETED. Customer has been notified.");
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/requests/view?id=" + requestId);
    }
}
