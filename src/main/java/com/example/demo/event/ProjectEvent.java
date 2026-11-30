package com.example.demo.event;

public record ProjectEvent(Long projectId, String type, Long entityId) {
}