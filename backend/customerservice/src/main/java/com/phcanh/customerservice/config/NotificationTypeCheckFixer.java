package com.phcanh.customerservice.config;

import com.phcanh.customerservice.entity.NotificationType;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Hibernate tạo CHECK cho cột enum lúc tạo bảng, nhưng ddl-auto=update không sửa lại khi enum thêm giá trị
 * (PAYMENT_REMINDER). Mỗi lần khởi động: khai báo lại cột (bỏ CHECK cũ gắn theo cột) rồi dựng CHECK theo NotificationType hiện tại.
 */
@Component
public class NotificationTypeCheckFixer implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public NotificationTypeCheckFixer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        String values = Arrays.stream(NotificationType.values())
                .map(t -> "'" + t.name() + "'")
                .collect(Collectors.joining(","));
        jdbc.execute("alter table notifications modify type varchar(20) not null");
        jdbc.execute("alter table notifications drop constraint if exists notifications_type_check");
        jdbc.execute("alter table notifications add constraint notifications_type_check check (type in (" + values + "))");
    }
}
