/**
 * Social inbound adapters (layer-first), split into three sub-layers: REST controllers
 * (plus the walk state-machine scheduler) in {@code controller}, request/response DTOs
 * in {@code dto} ({@code dto.request} / {@code dto.response}), and domain-model-to-DTO
 * mappers in {@code mapper}. Everything here is a driving trigger of application use cases.
 */
package com.fu.pets.social.presentation;