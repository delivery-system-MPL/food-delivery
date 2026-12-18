/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.repository.AddressRepository;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;

    @InjectMocks
    private AddressService addressService;

    @Test
    void shouldInsertThenLookupWithStrippedParts_whenFindOrCreate() {
        var address = new Address();
        when(addressRepository.findByCityAndStreetAndHouse("Springfield", "Main St", "1")).thenReturn(address);

        var result = addressService.findOrCreate(new AddressDto("  Springfield  ", " Main St", " 1 "));

        verify(addressRepository).insertIfAbsent("Springfield", "Main St", "1");
        verify(addressRepository).findByCityAndStreetAndHouse("Springfield", "Main St", "1");
        assertThat(result).isSameAs(address);
    }

    @Test
    void shouldPreserveCase_whenFindOrCreate() {
        when(addressRepository.findByCityAndStreetAndHouse("Springfield", "Main St", "1"))
                .thenReturn(new Address());

        addressService.findOrCreate(new AddressDto("Springfield", "Main St", "1"));

        verify(addressRepository).findByCityAndStreetAndHouse("Springfield", "Main St", "1");
        verify(addressRepository, never()).findByCityAndStreetAndHouse(
                org.mockito.ArgumentMatchers.eq("springfield"), any(), any());
    }
}