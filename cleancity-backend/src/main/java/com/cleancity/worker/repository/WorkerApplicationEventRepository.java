package com.cleancity.worker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleancity.worker.model.WorkerApplicationEvent;

public interface WorkerApplicationEventRepository extends JpaRepository<WorkerApplicationEvent, String> {
}
