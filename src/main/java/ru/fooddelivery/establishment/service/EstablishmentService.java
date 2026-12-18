/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.establishment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.admin.repository.UserRoleRepository;
import ru.fooddelivery.auth.entity.SecurityUser;
import ru.fooddelivery.auth.entity.User;
import ru.fooddelivery.auth.entity.UserRole;
import ru.fooddelivery.auth.repository.UserRepository;
import ru.fooddelivery.establishment.dto.EstablishmentRequest;
import ru.fooddelivery.establishment.dto.EstablishmentResponse;
import ru.fooddelivery.establishment.entity.Establishment;
import ru.fooddelivery.establishment.mapper.EstablishmentMapper;
import ru.fooddelivery.establishment.repository.EstablishmentRepository;
import ru.fooddelivery.establishment.repository.EstablishmentTypeRepository;
import ru.fooddelivery.shared.dto.PageResponse;
import ru.fooddelivery.shared.exception.InvalidRequestException;
import ru.fooddelivery.shared.exception.ResourceNotFoundException;
import ru.fooddelivery.shared.security.Roles;
import ru.fooddelivery.shared.service.AddressService;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EstablishmentService {

    private final EstablishmentRepository establishmentRepository;
    private final EstablishmentTypeRepository typeRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final AddressService addressService;
    private final EstablishmentAccess access;
    private final EstablishmentMapper mapper;

    public PageResponse<EstablishmentResponse> getAll(String type, Pageable pageable) {
        Page<Establishment> page = type == null || type.isBlank()
                ? establishmentRepository.findByActiveTrue(pageable)
                : establishmentRepository.findByActiveTrueAndTypeName(
                        type.strip().toUpperCase(Locale.ROOT), pageable);
        return PageResponse.from(page, mapper::toResponse);
    }

    public EstablishmentResponse getOne(Long id) {
        Establishment establishment = establishmentRepository.findWithDetailsById(id)
                .filter(Establishment::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Establishment not found: " + id));
        return mapper.toResponse(establishment);
    }

    @Transactional
    public EstablishmentResponse create(EstablishmentRequest request) {
        Establishment establishment = new Establishment();
        apply(establishment, request);
        establishmentRepository.save(establishment);
        log.info("Created establishment id={}", establishment.getId());
        return mapper.toResponse(establishment);
    }

    @Transactional
    public EstablishmentResponse update(Long id, EstablishmentRequest request, SecurityUser user) {
        access.requireManager(user, id);
        Establishment establishment = findActive(id);
        apply(establishment, request);
        log.info("Updated establishment id={}", id);
        return mapper.toResponse(establishment);
    }

    @Transactional
    public void deactivate(Long id) {
        findActive(id).setActive(false);
        log.info("Deactivated establishment id={}", id);
    }

    @Transactional
    public void addAdmin(Long establishmentId, Long userId) {
        findActive(establishmentId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        establishmentRepository.addAdmin(establishmentId, userId);
        UserRole role = userRoleRepository.findByName(Roles.ESTABLISHMENT_ADMIN)
                .orElseThrow(() -> new IllegalStateException("ESTABLISHMENT_ADMIN role is not seeded"));
        user.addRole(role);
        userRepository.save(user);
        log.info("Added admin userId={} establishmentId={}", userId, establishmentId);
    }

    public Establishment findActive(Long id) {
        return establishmentRepository.findById(id)
                .filter(Establishment::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Establishment not found: " + id));
    }

    private void apply(Establishment establishment, EstablishmentRequest request) {
        establishment.setType(typeRepository.findByName(request.type())
                .orElseThrow(() -> new InvalidRequestException("Unknown establishment type: " + request.type())));
        establishment.setName(request.name());
        establishment.setDescription(request.description());
        establishment.setAddress(addressService.findOrCreate(request.address()));
        establishment.setPhone(request.phone());
    }
}
