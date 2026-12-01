package com.datastraw.rosteriq.service;

import java.time.LocalDate;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import lombok.RequiredArgsConstructor;
import com.datastraw.rosteriq.exception.*;

@Repository
@RequiredArgsConstructor
class Records {
    private final EntityManager database;

    <T> T get(Class<T> type, UUID id) {
        return required(type, database.find(type, id));
    }

    <T> T lock(Class<T> type, UUID id) {
        return required(type, database.find(type, id, LockModeType.PESSIMISTIC_WRITE));
    }

    private <T> T required(Class<T> type, T value) {
        if (value == null) {
            throw new ResourceNotFoundException(type.getSimpleName() + " not found");
        }
        return value;
    }

    <T> T flush(T row) {
        database.persist(row);
        database.flush();
        return row;
    }

    static void period(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new BusinessValidationException("End date must be on or after start date");
        }
    }

    static boolean overlaps(LocalDate start, LocalDate end, LocalDate otherStart, LocalDate otherEnd) {
        return (end == null || !end.isBefore(otherStart)) && (otherEnd == null || !otherEnd.isBefore(start));
    }

    static String search(String value) {
        return value == null || value.isBlank() ? null : "%" + value.strip() + "%";
    }
}
