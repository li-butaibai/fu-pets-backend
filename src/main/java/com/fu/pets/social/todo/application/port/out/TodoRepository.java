package com.fu.pets.social.todo.application.port.out;

import com.fu.pets.social.todo.domain.Todo;

import java.util.List;
import java.util.Optional;

/**
 * Outbound (driven) port — persistence contract implemented by adapters.
 */
public interface TodoRepository {

    List<Todo> findAll();

    Optional<Todo> findById(Long id);

    Todo save(Todo todo);

    void deleteById(Long id);
}
