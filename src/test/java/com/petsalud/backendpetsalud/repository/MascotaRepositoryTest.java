package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Mascota;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
class MascotaRepositoryTest {

    @Autowired
    private MascotaRepository mascotaRepository;

    @Test
    void noPermiteGuardarDosMascotasConElMismoMicrochip() {
        mascotaRepository.saveAndFlush(Mascota.builder()
                .nombre("Luna")
                .microchip("0123456789")
                .build());

        assertThrows(DataIntegrityViolationException.class, () ->
                mascotaRepository.saveAndFlush(Mascota.builder()
                        .nombre("Simba")
                        .microchip("0123456789")
                        .build())
        );
    }
}
