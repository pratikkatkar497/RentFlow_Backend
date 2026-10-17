package com.RentFlow.dto.response;

import java.util.ArrayList;
import java.util.List;

public class PropertyDuplicateCheckResponseDTO {

    // =========================================================
    // Result
    // =========================================================

    private boolean possibleDuplicate;

    // =========================================================
    // Number of candidate properties
    // =========================================================

    private int candidateCount;

    // =========================================================
    // Candidates
    // =========================================================

    private List<PropertyDuplicateCandidateDTO> candidates =
            new ArrayList<>();

    // =========================================================
    // Constructor
    // =========================================================

    public PropertyDuplicateCheckResponseDTO() {
    }

    // =========================================================
    // Getters / Setters
    // =========================================================

    public boolean isPossibleDuplicate() {
        return possibleDuplicate;
    }

    public void setPossibleDuplicate(
            boolean possibleDuplicate) {

        this.possibleDuplicate =
                possibleDuplicate;
    }

    public int getCandidateCount() {
        return candidateCount;
    }

    public void setCandidateCount(
            int candidateCount) {

        this.candidateCount =
                candidateCount;
    }

    public List<PropertyDuplicateCandidateDTO>
    getCandidates() {

        return candidates;
    }

    public void setCandidates(
            List<PropertyDuplicateCandidateDTO>
                    candidates) {

        this.candidates =
                candidates;
    }
}