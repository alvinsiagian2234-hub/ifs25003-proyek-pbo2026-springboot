package org.delcom.ifs25003springbootdefectwise.domain.port;

import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiAnalysisResult;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiInspectionInput;

public interface AiService {
    boolean isEnabled();

    String getProviderName();

    String getModelName();

    String getPromptVersion();

    AiAnalysisResult analyzeInspection(AiInspectionInput input);
}
