/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

package ru.fooddelivery.shared.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fooddelivery.shared.dto.AddressDto;
import ru.fooddelivery.shared.entity.Address;
import ru.fooddelivery.shared.repository.AddressRepository;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;

    @Transactional
    public Address findOrCreate(AddressDto dto) {
        String city = dto.city().strip();
        String street = dto.street().strip();
        String house = dto.house().strip();
        addressRepository.insertIfAbsent(city, street, house);
        return addressRepository.findByCityAndStreetAndHouse(city, street, house);
    }
}
