package com.phcanh.productservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.math.BigDecimal;

/**
 * Bảng size_charts - quy đổi size VN sang US/UK/EU và chiều dài chân, theo từng thương hiệu.
 * Mỗi thương hiệu không có 2 dòng trùng vn_size.
 */
@Entity
@Table(name = "size_charts",
        uniqueConstraints = @UniqueConstraint(columnNames = {"brand_id", "vn_size"}))
@Getter
@Setter
@NoArgsConstructor
public class SizeChart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Bảng size là của thương hiệu, xóa thương hiệu thì xóa theo
    @ManyToOne(optional = false)
    @JoinColumn(name = "brand_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Brand brand;

    @Column(name = "vn_size", nullable = false, length = 10)
    private String vnSize;

    @Column(name = "us_size", length = 10)
    private String usSize;

    @Column(name = "uk_size", length = 10)
    private String ukSize;

    @Column(name = "eu_size", length = 10)
    private String euSize;

    @Column(name = "foot_length_cm", precision = 4, scale = 1)
    private BigDecimal footLengthCm;
}
