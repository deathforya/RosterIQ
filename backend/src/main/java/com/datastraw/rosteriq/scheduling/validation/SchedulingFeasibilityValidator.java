package com.datastraw.rosteriq.scheduling.validation;

import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityRequest;
import com.datastraw.rosteriq.scheduling.model.SchedulingFeasibilityResult;

public interface SchedulingFeasibilityValidator {
    SchedulingFeasibilityResult validate(SchedulingFeasibilityRequest request);
}
