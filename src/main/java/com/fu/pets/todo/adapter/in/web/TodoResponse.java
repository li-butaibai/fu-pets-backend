package com.fu.pets.todo.adapter.in.web;

import com.fu.pets.todo.domain.Todo;

import java.time.LocalDateTime;

public record TodoResponse(
        Long id,
        String title,
        boolean completed,
        LocalDateTime createdAt
) {
    public static TodoResponse from(Todo todo) {
        return new TodoResponse(
                todo.getId(),
                todo.getTitle(),
                todo.isCompleted(),
                todo.getCreatedAt()
        );
    }
}
