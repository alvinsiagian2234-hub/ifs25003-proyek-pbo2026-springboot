package org.delcom.ifs25003springbootdefectwise.usecase.inspection;

import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase.FindingCommand;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FindingCommandTest {

    @Test
    void treatsEvidenceAsValueAndDoesNotExposeRawBytesInToString() {
        byte[] sourceBytes = {1, 2, 3};
        FindingCommand first = new FindingCommand(4, 2, DefectSeverity.HIGH, "Seam", sourceBytes,
                "evidence.png", "image/png", null);
        sourceBytes[0] = 9;
        FindingCommand second = new FindingCommand(4, 2, DefectSeverity.HIGH, "Seam", new byte[]{1, 2, 3},
                "evidence.png", "image/png", null);

        assertThat(first.equals(first)).isTrue();
        assertThat(first.equals(null)).isFalse();
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first.toString()).contains("evidenceBytes=byte[3]").doesNotContain("1, 2, 3");

        byte[] returnedBytes = first.evidenceBytes();
        returnedBytes[0] = 8;
        assertThat(first).isEqualTo(second);

        assertDifferent(first, new FindingCommand(5, 2, DefectSeverity.HIGH, "Seam", new byte[]{1, 2, 3},
                "evidence.png", "image/png", null));
        assertDifferent(first, new FindingCommand(4, 3, DefectSeverity.HIGH, "Seam", new byte[]{1, 2, 3},
                "evidence.png", "image/png", null));
        assertDifferent(first, new FindingCommand(4, 2, DefectSeverity.LOW, "Seam", new byte[]{1, 2, 3},
                "evidence.png", "image/png", null));
        assertDifferent(first, new FindingCommand(4, 2, DefectSeverity.HIGH, "Other", new byte[]{1, 2, 3},
                "evidence.png", "image/png", null));
        assertDifferent(first, new FindingCommand(4, 2, DefectSeverity.HIGH, "Seam", new byte[]{1, 2, 4},
                "evidence.png", "image/png", null));
        assertDifferent(first, new FindingCommand(4, 2, DefectSeverity.HIGH, "Seam", new byte[]{1, 2, 3},
                "other.png", "image/png", null));
        assertDifferent(first, new FindingCommand(4, 2, DefectSeverity.HIGH, "Seam", new byte[]{1, 2, 3},
                "evidence.png", "image/jpeg", null));
        assertDifferent(first, new FindingCommand(4, 2, DefectSeverity.HIGH, "Seam", new byte[]{1, 2, 3},
                "evidence.png", "image/png", "existing.png"));

        FindingCommand withoutEvidence = new FindingCommand(4, 2, DefectSeverity.HIGH, "Seam", null,
                null, null, null);
        assertThat(withoutEvidence.evidenceBytes()).isNull();
        assertThat(withoutEvidence.toString()).contains("evidenceBytes=null");
    }

    private static void assertDifferent(FindingCommand first, FindingCommand different) {
        assertThat(first).isNotEqualTo(different);
    }
}
