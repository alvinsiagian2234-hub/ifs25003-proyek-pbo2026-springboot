package org.delcom.ifs25003springbootdefectwise.domain;

import org.delcom.ifs25003springbootdefectwise.domain.entity.*;
import org.delcom.ifs25003springbootdefectwise.domain.enums.*;
import org.delcom.ifs25003springbootdefectwise.domain.exception.*;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

class DomainEntitiesTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 10, 0);

    @Test
    void userCanBeSerializedForHttpSessionPersistence() throws Exception {
        User user = new User(1, "admin", "hash", "Admin Name", UserRole.ADMIN, true, null, NOW, NOW);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(user);
        }

        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            assertThat(input.readObject()).isEqualTo(user);
        }
    }

    @Test
    void userValidationsAndTransformations() {
        User u = new User(1, " admin ", "hash", " Admin Name ", UserRole.ADMIN, true, null, NOW, NOW);
        assertThat(u.username()).isEqualTo("admin");
        assertThat(u.fullName()).isEqualTo("Admin Name");

        User updatedProfile = u.withProfile("New Name", "pic.png", NOW.plusHours(1));
        assertThat(updatedProfile.fullName()).isEqualTo("New Name");
        assertThat(updatedProfile.photoPath()).isEqualTo("pic.png");

        User updatedPw = u.withPasswordHash("hash2", NOW.plusHours(2));
        assertThat(updatedPw.passwordHash()).isEqualTo("hash2");

        User updatedRole = u.withRoleAndActive(UserRole.QC_INSPECTOR, false, NOW.plusHours(3));
        assertThat(updatedRole.role()).isEqualTo(UserRole.QC_INSPECTOR);
        assertThat(updatedRole.active()).isFalse();

        assertThatThrownBy(() -> new User(null, null, "h", "N", UserRole.ADMIN, true, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(null, "  ", "h", "N", UserRole.ADMIN, true, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(null, "u", null, "N", UserRole.ADMIN, true, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(null, "u", " ", "N", UserRole.ADMIN, true, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(null, "u", "h", null, UserRole.ADMIN, true, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(null, "u", "h", " ", UserRole.ADMIN, true, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new User(null, "u", "h", "N", null, true, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void productAndDefectCategoryValidations() {
        Product p = new Product(1, " sku-01 ", " Kaos Polo ", " Kaos ", "desc", true, NOW, NOW);
        assertThat(p.sku()).isEqualTo("SKU-01");
        assertThat(p.name()).isEqualTo("Kaos Polo");
        assertThat(p.productType()).isEqualTo("Kaos");

        assertThatThrownBy(() -> new Product(null, null, "N", "T", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Product(null, " ", "N", "T", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Product(null, "S", null, "T", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Product(null, "S", " ", "T", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Product(null, "S", "N", null, null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Product(null, "S", "N", " ", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);

        DefectCategory c = new DefectCategory(1, " seam ", " Jahitan ", "desc", true, NOW, NOW);
        assertThat(c.code()).isEqualTo("SEAM");
        assertThat(c.name()).isEqualTo("Jahitan");

        assertThatThrownBy(() -> new DefectCategory(null, null, "N", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new DefectCategory(null, " ", "N", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new DefectCategory(null, "C", null, null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new DefectCategory(null, "C", " ", null, true, NOW, NOW)).isInstanceOf(ValidationException.class);
    }

    @Test
    void productionOrderAndBatchValidations() {
        ProductionOrder o = new ProductionOrder(1, " po-1 ", 1, "REF", 100, LocalDate.of(2026, 7, 1),
                ProductionOrderStatus.DRAFT, null, 1, NOW, NOW);
        assertThat(o.orderNumber()).isEqualTo("PO-1");

        assertThatThrownBy(() -> new ProductionOrder(null, null, 1, null, 10, null, ProductionOrderStatus.DRAFT, null, 1, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionOrder(null, " ", 1, null, 10, null, ProductionOrderStatus.DRAFT, null, 1, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionOrder(null, "PO", null, null, 10, null, ProductionOrderStatus.DRAFT, null, 1, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionOrder(null, "PO", 1, null, 0, null, ProductionOrderStatus.DRAFT, null, 1, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionOrder(null, "PO", 1, null, 10, null, null, null, 1, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionOrder(null, "PO", 1, null, 10, null, ProductionOrderStatus.DRAFT, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);

        ProductionBatch b = new ProductionBatch(1, " b-01 ", 1, 500, 100, ProductionBatchStatus.IN_PROGRESS, NOW, null, null, NOW, NOW);
        assertThat(b.batchCode()).isEqualTo("B-01");

        assertThatThrownBy(() -> new ProductionBatch(null, null, 1, 10, 0, ProductionBatchStatus.PLANNED, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionBatch(null, " ", 1, 10, 0, ProductionBatchStatus.PLANNED, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionBatch(null, "B", null, 10, 0, ProductionBatchStatus.PLANNED, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionBatch(null, "B", 1, 0, 0, ProductionBatchStatus.PLANNED, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionBatch(null, "B", 1, 10, -1, ProductionBatchStatus.PLANNED, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionBatch(null, "B", 1, 10, 11, ProductionBatchStatus.PLANNED, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ProductionBatch(null, "B", 1, 10, 5, null, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void inspectionAndFindingValidations() {
        Inspection i = new Inspection(1, 1, 2, InspectionType.FINAL, InspectionStatus.DRAFT, 100, 82, 12, 6, "ok", NOW, NOW, NOW);
        assertThat(i.inspectedQuantity()).isEqualTo(100);

        assertThatThrownBy(() -> new Inspection(null, null, 1, InspectionType.INITIAL, InspectionStatus.DRAFT, 10, 10, 0, 0, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, null, InspectionType.INITIAL, InspectionStatus.DRAFT, 10, 10, 0, 0, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, 1, null, InspectionStatus.DRAFT, 10, 10, 0, 0, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, 1, InspectionType.INITIAL, null, 10, 10, 0, 0, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, 1, InspectionType.INITIAL, InspectionStatus.DRAFT, 0, 0, 0, 0, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, 1, InspectionType.INITIAL, InspectionStatus.DRAFT, 10, -1, 11, 0, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, 1, InspectionType.INITIAL, InspectionStatus.DRAFT, 10, 11, -1, 0, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, 1, InspectionType.INITIAL, InspectionStatus.DRAFT, 10, 11, 0, -1, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new Inspection(null, 1, 1, InspectionType.INITIAL, InspectionStatus.DRAFT, 10, 5, 2, 1, null, NOW, NOW, NOW))
                .isInstanceOf(ValidationException.class);

        InspectionFinding f = new InspectionFinding(null, null, 1, 5, DefectSeverity.HIGH, " Jahitan lepas ", "e.png", NOW);
        assertThat(f.description()).isEqualTo("Jahitan lepas");
        assertThat(f.withInspectionId(99).inspectionId()).isEqualTo(99);

        assertThatThrownBy(() -> new InspectionFinding(null, 1, null, 1, DefectSeverity.LOW, "d", null, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new InspectionFinding(null, 1, 1, 0, DefectSeverity.LOW, "d", null, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new InspectionFinding(null, 1, 1, 1, null, "d", null, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new InspectionFinding(null, 1, 1, 1, DefectSeverity.LOW, null, null, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new InspectionFinding(null, 1, 1, 1, DefectSeverity.LOW, " ", null, NOW)).isInstanceOf(ValidationException.class);
    }

    @Test
    void correctiveActionAiAnalysisActivityLogAndExceptions() {
        LocalDate today = LocalDate.of(2026, 6, 10);
        CorrectiveAction openOverdue = new CorrectiveAction(1, 1, 1, " Fix ", " Desc ", "Plan", 3,
                today.minusDays(1), CorrectiveActionStatus.OPEN, null, null, 2, null, null, NOW, NOW);
        assertThat(openOverdue.title()).isEqualTo("Fix");
        assertThat(openOverdue.isOverdue(today)).isTrue();

        CorrectiveAction notDueYet = new CorrectiveAction(2, 1, null, "Fix", "Desc", null, 3,
                today, CorrectiveActionStatus.OPEN, null, null, 2, null, null, NOW, NOW);
        assertThat(notDueYet.isOverdue(today)).isFalse();

        CorrectiveAction noDue = new CorrectiveAction(3, 1, null, "Fix", "Desc", null, 3,
                null, CorrectiveActionStatus.OPEN, null, null, 2, null, null, NOW, NOW);
        assertThat(noDue.isOverdue(today)).isFalse();

        for (CorrectiveActionStatus terminal : new CorrectiveActionStatus[]{
                CorrectiveActionStatus.VERIFIED, CorrectiveActionStatus.CLOSED, CorrectiveActionStatus.REJECTED}) {
            CorrectiveAction ca = new CorrectiveAction(4, 1, null, "Fix", "Desc", null, 3,
                    today.minusDays(5), terminal, null, null, 2, null, null, NOW, NOW);
            assertThat(ca.isOverdue(today)).isFalse();
        }

        assertThatThrownBy(() -> new CorrectiveAction(null, null, null, "T", "D", null, 1, null, CorrectiveActionStatus.OPEN, null, null, 1, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new CorrectiveAction(null, 1, null, null, "D", null, 1, null, CorrectiveActionStatus.OPEN, null, null, 1, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new CorrectiveAction(null, 1, null, " ", "D", null, 1, null, CorrectiveActionStatus.OPEN, null, null, 1, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new CorrectiveAction(null, 1, null, "T", null, null, 1, null, CorrectiveActionStatus.OPEN, null, null, 1, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new CorrectiveAction(null, 1, null, "T", " ", null, 1, null, CorrectiveActionStatus.OPEN, null, null, 1, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new CorrectiveAction(null, 1, null, "T", "D", null, null, null, CorrectiveActionStatus.OPEN, null, null, 1, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new CorrectiveAction(null, 1, null, "T", "D", null, 1, null, null, null, null, 1, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new CorrectiveAction(null, 1, null, "T", "D", null, 1, null, CorrectiveActionStatus.OPEN, null, null, null, null, null, NOW, NOW))
                .isInstanceOf(ValidationException.class);

        AiAnalysis ai = new AiAnalysis(1, 1, 2, null, "openai-compatible", "gpt-4o-mini", "v1", "{}", AiAnalysisStatus.GENERATED, null, NOW, null);
        assertThat(ai.status()).isEqualTo(AiAnalysisStatus.GENERATED);
        assertThatThrownBy(() -> new AiAnalysis(null, null, 1, null, "p", "m", "v", null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, null, null, "p", "m", "v", null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, 1, null, null, "m", "v", null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, 1, null, " ", "m", "v", null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, 1, null, "p", null, "v", null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, 1, null, "p", " ", "v", null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, 1, null, "p", "m", null, null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, 1, null, "p", "m", " ", null, AiAnalysisStatus.FAILED, "E", NOW, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new AiAnalysis(null, 1, 1, null, "p", "m", "v", null, null, "E", NOW, null)).isInstanceOf(ValidationException.class);

        ActivityLog log = new ActivityLog(1, 1, "USER", 1, "LOGIN", "ok", NOW);
        assertThat(log.action()).isEqualTo("LOGIN");
        assertThatThrownBy(() -> new ActivityLog(null, 1, null, 1, "A", null, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ActivityLog(null, 1, " ", 1, "A", null, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ActivityLog(null, 1, "E", 1, null, null, NOW)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> new ActivityLog(null, 1, "E", 1, " ", null, NOW)).isInstanceOf(ValidationException.class);

        RuntimeException cause = new RuntimeException("root");
        assertThat(new DomainException("m").getMessage()).isEqualTo("m");
        assertThat(new DomainException("m", cause).getCause()).isSameAs(cause);
        assertThat(new EntityNotFoundException("nf").getMessage()).isEqualTo("nf");
        assertThat(new AuthorizationException("no").getMessage()).isEqualTo("no");
        AiServiceException aiEx = new AiServiceException("AI_TIMEOUT", "timeout");
        assertThat(aiEx.getErrorCode()).isEqualTo("AI_TIMEOUT");
        assertThat(new AiServiceException("AI_ERR", "err", cause).getCause()).isSameAs(cause);
        assertThat(new FileStorageException("fs").getMessage()).isEqualTo("fs");
        assertThat(new FileStorageException("fs", cause).getCause()).isSameAs(cause);
    }
}
