package com.phcanh.productservice.config;

import com.phcanh.productservice.entity.Brand;
import com.phcanh.productservice.entity.SizeChart;
import com.phcanh.productservice.repository.BrandRepository;
import com.phcanh.productservice.repository.SizeChartRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Bảng quy đổi size nam phổ biến (38–43) cho mọi thương hiệu đang có, chỉ chạy khi bảng size_charts còn trống. */
@Component
public class DataSeeder implements CommandLineRunner {

    // vn, us, uk, eu, chiều dài chân (cm)
    private static final String[][] ROWS = {
            {"38", "5.5", "5", "38", "24.0"},
            {"39", "6.5", "6", "39", "24.5"},
            {"40", "7", "6.5", "40", "25.0"},
            {"41", "8", "7", "41", "26.0"},
            {"42", "8.5", "7.5", "42", "26.5"},
            {"43", "9.5", "8.5", "43", "27.5"},
    };

    private final SizeChartRepository sizeChartRepository;
    private final BrandRepository brandRepository;

    public DataSeeder(SizeChartRepository sizeChartRepository, BrandRepository brandRepository) {
        this.sizeChartRepository = sizeChartRepository;
        this.brandRepository = brandRepository;
    }

    @Override
    public void run(String... args) {
        if (sizeChartRepository.count() > 0) return;
        for (Brand brand : brandRepository.findAll()) {
            for (String[] r : ROWS) {
                SizeChart c = new SizeChart();
                c.setBrand(brand);
                c.setVnSize(r[0]);
                c.setUsSize(r[1]);
                c.setUkSize(r[2]);
                c.setEuSize(r[3]);
                c.setFootLengthCm(new BigDecimal(r[4]));
                sizeChartRepository.save(c);
            }
        }
    }
}
