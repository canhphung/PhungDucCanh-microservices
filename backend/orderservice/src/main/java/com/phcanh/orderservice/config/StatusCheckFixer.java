package com.phcanh.orderservice.config;

import com.phcanh.orderservice.entity.OrderStatus;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Hibernate tạo CHECK constraint cho cột enum lúc tạo bảng, nhưng ddl-auto=update không sửa lại khi enum thêm giá trị
 * (ví dụ RETURNED). Mỗi lần khởi động dựng lại orders_status_check theo OrderStatus hiện tại.
 */
@Component
public class StatusCheckFixer implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public StatusCheckFixer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        String values = Arrays.stream(OrderStatus.values())
                .map(s -> "'" + s.name() + "'")
                .collect(Collectors.joining(","));
        jdbc.execute("alter table orders drop constraint if exists orders_status_check");
        jdbc.execute("alter table orders add constraint orders_status_check check (status in (" + values + "))");
    }
}
