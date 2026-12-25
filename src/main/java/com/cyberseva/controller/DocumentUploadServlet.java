package com.cyberseva.controller;

import com.cyberseva.exception.CyberSevaException;
import com.cyberseva.security.CsrfTokenUtil;
import com.cyberseva.security.InputValidator;
import com.cyberseva.security.SessionUtil;
import com.cyberseva.service.DocumentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;

@WebServlet(urlPatterns = {"/documents/upload"})
@MultipartConfig(
        fileSizeThreshold = 512 * 1024,
        maxFileSize = 5 * 1024 * 1024,
        maxRequestSize = 6 * 1024 * 1024
)
public class DocumentUploadServlet extends HttpServlet {
    private final DocumentService documentService = new DocumentService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        CsrfTokenUtil.requireValidToken(req);

        String reqIdRaw = req.getParameter("requestId");
        long requestId;
        try {
            requestId = InputValidator.requirePositiveLong(reqIdRaw, "request ID");
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
            resp.sendRedirect(req.getContextPath() + "/customer/requests");
            return;
        }

        try {
            String reqDocRaw = req.getParameter("requiredDocumentId");
            Long requiredDocId = (reqDocRaw != null && !reqDocRaw.isBlank())
                    ? InputValidator.requirePositiveLong(reqDocRaw, "required document ID")
                    : null;

            Part filePart = req.getPart("documentFile");
            if (filePart == null || filePart.getSize() == 0) {
                throw new CyberSevaException("Please select a file to upload.", 400);
            }

            documentService.uploadAdditionalDocument(
                    requestId,
                    SessionUtil.getUserRole(req),
                    SessionUtil.getUserId(req),
                    SessionUtil.getUserEmail(req),
                    SessionUtil.getCustomerId(req),
                    requiredDocId,
                    filePart.getSubmittedFileName(),
                    filePart.getContentType(),
                    filePart.getInputStream(),
                    SessionUtil.getClientIp(req),
                    SessionUtil.getUserAgent(req)
            );
            SessionUtil.setFlashSuccess(req, "Document uploaded securely.");
        } catch (CyberSevaException ex) {
            SessionUtil.setFlashError(req, ex.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/requests/view?id=" + requestId);
    }
}
