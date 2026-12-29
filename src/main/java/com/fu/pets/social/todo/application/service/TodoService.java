package com.fu.pets.social.todo.application.service;

import com.fu.pets.social.todo.application.port.in.TodoUseCase;
import com.fu.pets.social.todo.application.port.out.TodoRepository;
import com.fu.pets.social.todo.domain.Todo;
import com.fu.pets.social.todo.domain.TodoNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Use-case implementation — orchestrates the domain via the outbound port.
 */
@Service
public class TodoService implements TodoUseCase {

    private final TodoRepository repository;

    public TodoService(TodoRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Todo> findAll() {
        return repository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Todo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new TodoNotFoundException(id));
    }

    @Override
    @Transactional
    public Todo create(String title, boolean completed) {
        return repository.save(new Todo(title, completed));
    }

    @Override
    @Transactional
    public Todo update(Long id, String title, boolean completed) {
        Todo todo = findById(id);
        todo.setTitle(title);
        todo.setCompleted(completed);
        return repository.save(todo);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (repository.findById(id).isEmpty()) {
            throw new TodoNotFoundException(id);
        }
        repository.deleteById(id);
    }
}
