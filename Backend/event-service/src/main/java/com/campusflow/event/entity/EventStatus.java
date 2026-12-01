package com.campusflow.event.entity;

/** Cycle de vie d'un evenement : DRAFT -> PUBLISHED -> CANCELLED. */
public enum EventStatus {
    DRAFT,
    PUBLISHED,
    CANCELLED
}
