package com.cleancity.worker.api;

import java.time.Instant;

import com.cleancity.worker.model.WorkerShift;

public record WorkerShiftResponse(
		boolean onShift,
		String shiftId,
		Instant startedAt,
		Instant endedAt,
		long openTaskCount) {

	public static WorkerShiftResponse from(WorkerShift shift, long openTaskCount) {
		return new WorkerShiftResponse(
				shift != null && shift.getEndedAt() == null,
				shift == null ? null : shift.getId(),
				shift == null ? null : shift.getStartedAt(),
				shift == null ? null : shift.getEndedAt(),
				openTaskCount);
	}
}
