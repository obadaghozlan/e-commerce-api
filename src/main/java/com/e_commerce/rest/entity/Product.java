package com.e_commerce.rest.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long productId;

    @Version
    @Column(nullable = false)
    @ColumnDefault("0")
    @JsonIgnore
    private long version;

    private String productName;

    @Column(precision = 10, scale = 2)
    private BigDecimal productPrice;
    private int stockQuantity;
    private String productDescription;

    @Column(nullable = false)
    @ColumnDefault("true")
    private boolean active = true;

    @ManyToMany
    @JoinTable(
            name = "product_category",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private List<Category> categories;

}
