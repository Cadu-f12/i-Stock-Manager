package com.istock.system.schema;

import com.istock.system.entities.PastilleSkuSequence;
import com.istock.system.repository.PastilleSkuSequenceRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.math.BigInteger;

@Component
public class PastilleSkuSequenceInitializer implements ApplicationRunner {

    private static final long SEQUENCE_ID = 1L;

    private final PastilleSkuSequenceRepository sequenceRepository;

    public PastilleSkuSequenceInitializer(PastilleSkuSequenceRepository sequenceRepository) {
        this.sequenceRepository = sequenceRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (sequenceRepository.existsById(SEQUENCE_ID)) {
            return;
        }

        try {
            sequenceRepository.saveAndFlush(new PastilleSkuSequence(SEQUENCE_ID, BigInteger.ZERO));
        } catch (DataIntegrityViolationException exception) {
            if (!sequenceRepository.existsById(SEQUENCE_ID)) {
                throw exception;
            }
        }
    }
}
