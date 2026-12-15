package com.github.matheusmarqs1.study_slot.dto.request;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

public record CreateReservationRequest(

    @NotNull(message = "User ID is required")
    Long userId,

    @NotNull(message = "Room ID is required")
    Long roomId,

    @NotNull(message = "Start time is required")
    @Future(message = "Start time must be in the future")
    Instant startsAt,

    @NotNull(message = "End time is required")
    Instant endsAt
) {
    @JsonIgnore
    @AssertTrue(message = "End time must be after start time")
    public boolean isEndAfterStart(){
        return startsAt == null || endsAt == null || endsAt.isAfter(startsAt);
    }
}
