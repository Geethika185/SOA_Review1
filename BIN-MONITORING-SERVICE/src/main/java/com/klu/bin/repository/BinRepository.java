package com.klu.bin.repository;

import com.klu.bin.entity.Bin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BinRepository extends JpaRepository<Bin, Long> {

    Optional<Bin> findByBinCode(String binCode);

    List<Bin> findByFillLevelGreaterThanEqual(int threshold);
}