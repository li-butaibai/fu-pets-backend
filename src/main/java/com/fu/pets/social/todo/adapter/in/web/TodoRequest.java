package com.fu.pets.social.todo.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TodoRequest(
        @NotBlank @Size(max = 200) String title,
        boolean completed
) {
}
