package com.crm.email.model.enums;

public enum EmailStatus {
    PENDING("Ожидает отправки"),
    SENT("Отправлено"),
    FAILED("Ошибка отправки"),
    RECEIVED("Получено");

    private final String description;

    EmailStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
