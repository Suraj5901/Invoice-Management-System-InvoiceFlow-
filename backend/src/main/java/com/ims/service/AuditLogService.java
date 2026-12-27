package com.ims.service;

import com.ims.entity.AuditLog;
import com.ims.entity.User;
import com.ims.repository.AuditLogRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public void record(Long businessId, String action, String entityType, Long entityId, String details) {
        Long actorId = null;
        String actorUsername = "system";
        try {
            User actor = securityUtils.getCurrentUserOrThrow();
            actorId = actor.getId();
            actorUsername = actor.getUsername();
        } catch (Exception ignored) {
            // System-initiated action (e.g., scheduler / bootstrap)
        }
        auditLogRepository.save(AuditLog.builder()
                .businessId(businessId)
                .actorUserId(actorId)
                .actorUsername(actorUsername)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .details(details != null && details.length() > 500 ? details.substring(0, 500) : details)
                .build());
    }
}
