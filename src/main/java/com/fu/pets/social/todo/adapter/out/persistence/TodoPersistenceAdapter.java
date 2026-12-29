package com.fu.pets.social.todo.adapter.out.persistence;

import com.fu.pets.social.todo.application.port.out.TodoRepository;
import com.fu.pets.social.todo.domain.Todo;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter — adapts the persistence port to Spring Data JPA.
 */
@Component
public class TodoPersistenceAdapter implements TodoRepository {

    private final TodoJpaRepository jpaRepository;

    public TodoPersistenceAdapter(TodoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Todo> findAll() {
        return jpaRepository.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Todo> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Todo save(Todo todo) {
        return toDomain(jpaRepository.save(toEntity(todo)));
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }

    private Todo toDomain(TodoJpaEntity entity) {
        Todo todo = new Todo();
        todo.setId(entity.getId());
        todo.setTitle(entity.getTitle());
        todo.setCompleted(entity.isCompleted());
        todo.setCreatedAt(entity.getCreatedAt());
        return todo;
    }

    private TodoJpaEntity toEntity(Todo todo) {
        TodoJpaEntity entity = new TodoJpaEntity();
        entity.setId(todo.getId());
        entity.setTitle(todo.getTitle());
        entity.setCompleted(todo.isCompleted());
        entity.setCreatedAt(todo.getCreatedAt());
        return entity;
    }
}
