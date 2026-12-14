package com.pycoder.createrefine.probability;

/** CPT's three primary results plus CR's critical-success specialization. */
public enum RefinementOutcome {
    SUCCESS,
    CRITICAL_SUCCESS,
    MISS,
    FAILURE,
    /** Legacy in-memory values retained during the v1 integration transition. */
    DAMAGED,
    DESTROYED
}
