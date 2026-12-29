package com.fu.pets.social.todo.application.port.in;

import com.fu.pets.social.todo.domain.Todo;

import java.util.List;

/**
 * Inbound (driving) port — the use-case contract exposed to adapters.
 */
public interface TodoUseCase {

    List<Todo> findAll();

    Todo findById(Long id);

    Todo create(String title, boolean completed);

    Todo update(Long id, String title, boolean completed);

    void delete(Long id);
}
