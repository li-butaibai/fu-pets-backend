package com.fu.pets.social.todo.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TodoJpaRepository extends JpaRepository<TodoJpaEntity, Long> {
}
